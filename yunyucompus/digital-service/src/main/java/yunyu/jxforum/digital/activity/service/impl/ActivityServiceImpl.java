package yunyu.jxforum.digital.activity.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.digital.activity.dto.ActivityCreateRequest;
import yunyu.jxforum.digital.activity.dto.ActivityUpdateRequest;
import yunyu.jxforum.digital.activity.entity.Activity;
import yunyu.jxforum.digital.activity.entity.ActivityParticipant;
import yunyu.jxforum.digital.activity.mapper.ActivityMapper;
import yunyu.jxforum.digital.activity.mapper.ActivityParticipantMapper;
import yunyu.jxforum.digital.activity.service.ActivityService;
import yunyu.jxforum.digital.activity.vo.ActivityParticipantVO;
import yunyu.jxforum.digital.activity.vo.ActivityVO;
import yunyu.jxforum.digital.points.service.PointsService;

/**
 * 活动服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityServiceImpl implements ActivityService {

    /** 草稿：运营编辑中，用户端不可见。 */
    private static final String STATUS_DRAFT = "draft";
    /** 已发布：用户端可见，未到开始时间。 */
    private static final String STATUS_PUBLISHED = "published";
    /** 进行中：开始时间已到、结束时间未到。 */
    private static final String STATUS_ONGOING = "ongoing";
    /** 已结束：过了结束时间。 */
    private static final String STATUS_ENDED = "ended";

    private final ActivityMapper activityMapper;
    private final ActivityParticipantMapper participantMapper;
    private final PointsService pointsService;

    @Override
    public PageResult<ActivityVO> list(Long schoolId, String status, int page, int size) {
        Page<Activity> p = activityMapper.selectPage(Page.of(page, size),
                Wrappers.<Activity>lambdaQuery()
                        .in(status == null || status.isBlank(),
                                Activity::getStatus, STATUS_PUBLISHED, STATUS_ONGOING)
                        .eq(status != null && !status.isBlank(), Activity::getStatus, status)
                        .eq(schoolId != null, Activity::getSchoolId, schoolId)
                        .eq(Activity::getEnabled, 1)
                        .orderByDesc(Activity::getSort)
                        .orderByDesc(Activity::getStartTime));
        return PageResult.of(p.getRecords().stream().map(ActivityVO::of).toList(),
                p.getTotal(), page, size);
    }

    @Override
    public ActivityVO detail(Long id) {
        Activity a = activityMapper.selectById(id);
        if (a == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        return ActivityVO.of(a);
    }

    @Override
    public PageResult<ActivityVO> mine(Long userId, int page, int size) {
        Page<ActivityParticipant> pp = participantMapper.selectPage(Page.of(page, size),
                Wrappers.<ActivityParticipant>lambdaQuery()
                        .eq(ActivityParticipant::getUserId, userId)
                        .eq(ActivityParticipant::getStatus, "joined")
                        .orderByDesc(ActivityParticipant::getJoinedAt));
        List<ActivityVO> vos = pp.getRecords().stream()
                .map(p -> activityMapper.selectById(p.getActivityId()))
                .filter(Objects::nonNull)
                .map(ActivityVO::of)
                .toList();
        return PageResult.of(vos, pp.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActivityParticipantVO join(Long userId, Long activityId) {
        Activity a = activityMapper.selectById(activityId);
        if (a == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        if (!STATUS_PUBLISHED.equals(a.getStatus()) && !STATUS_ONGOING.equals(a.getStatus())) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "活动未开放报名");
        }
        long joined = participantMapper.selectCount(Wrappers.<ActivityParticipant>lambdaQuery()
                .eq(ActivityParticipant::getActivityId, activityId)
                .eq(ActivityParticipant::getUserId, userId));
        if (joined > 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "您已报名该活动");
        }
        // 先插入报名记录（唯一键兜底并发重复报名）
        ActivityParticipant p = new ActivityParticipant();
        p.setActivityId(activityId);
        p.setUserId(userId);
        p.setStatus("joined");
        p.setJoinedAt(Instant.now().toEpochMilli());
        p.setCreatedAt(p.getJoinedAt());
        try {
            participantMapper.insert(p);
        } catch (DuplicateKeyException e) {
            // 并发重复报名：直接返回已有记录，不自增人数
            ActivityParticipant dup = participantMapper.selectOne(Wrappers.<ActivityParticipant>lambdaQuery()
                    .eq(ActivityParticipant::getActivityId, activityId)
                    .eq(ActivityParticipant::getUserId, userId));
            return ActivityParticipantVO.of(dup);
        }
        // 插入成功后原子自增，防超额
        // 限人数活动（max_participants>0）：current_participants < max_participants 才允许
        // 无限活动（max_participants=0）：不校验人数
        int rows = activityMapper.update(null, Wrappers.<Activity>lambdaUpdate()
                .eq(Activity::getId, activityId)
                .and(w -> w.eq(Activity::getMaxParticipants, 0)
                        .or().apply("current_participants < max_participants"))
                .setSql("current_participants = current_participants + 1"));
        if (rows == 0) {
            // 已满：回滚刚插入的记录
            participantMapper.deleteById(p.getId());
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "活动人数已满");
        }
        int reward = a.getRewardPoints() == null ? 0 : a.getRewardPoints();
        if (reward > 0) {
            pointsService.earn(userId, reward, "activity", "act:" + activityId, "活动参与奖励+" + reward);
        }
        log.info("[ACTIVITY] 报名 userId={} activityId={} reward={}", userId, activityId, reward);
        return ActivityParticipantVO.of(p);
    }

    @Override
    public PageResult<ActivityVO> adminPage(int page, int size, String keyword, Long id) {
        Page<Activity> p = activityMapper.selectPage(Page.of(page, size),
                Wrappers.<Activity>lambdaQuery()
                        .eq(id != null, Activity::getId, id)
                        .and(StringUtils.hasText(keyword), w -> w
                                .like(Activity::getTitle, keyword)
                                .or().like(Activity::getSubtitle, keyword))
                        .orderByDesc(Activity::getSort).orderByDesc(Activity::getCreatedAt));
        return PageResult.of(p.getRecords().stream().map(ActivityVO::of).toList(), p.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActivityVO create(ActivityCreateRequest request) {
        long now = Instant.now().toEpochMilli();
        Activity a = new Activity();
        a.setTitle(request.getTitle());
        a.setSubtitle(request.getSubtitle());
        a.setCoverUrl(request.getCoverUrl());
        a.setContent(request.getContent());
        a.setActivityType(request.getActivityType() == null ? "normal" : request.getActivityType());
        a.setStartTime(request.getStartTime());
        a.setEndTime(request.getEndTime());
        a.setLocation(request.getLocation());
        a.setMaxParticipants(request.getMaxParticipants() == null ? 0 : request.getMaxParticipants());
        a.setCurrentParticipants(0);
        a.setStatus(request.getStatus() == null ? STATUS_DRAFT : request.getStatus());
        a.setRewardPoints(request.getRewardPoints() == null ? 0 : request.getRewardPoints());
        a.setSchoolId(request.getSchoolId());
        a.setSort(request.getSort() == null ? 0 : request.getSort());
        a.setEnabled(request.getEnabled() == null ? 1 : request.getEnabled());
        a.setCreatedAt(now);
        a.setUpdatedAt(now);
        activityMapper.insert(a);
        return ActivityVO.of(a);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActivityVO update(Long id, ActivityUpdateRequest request) {
        Activity a = activityMapper.selectById(id);
        if (a == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        if (request.getTitle() != null) {
            a.setTitle(request.getTitle());
        }
        if (request.getSubtitle() != null) {
            a.setSubtitle(request.getSubtitle());
        }
        if (request.getCoverUrl() != null) {
            a.setCoverUrl(request.getCoverUrl());
        }
        if (request.getContent() != null) {
            a.setContent(request.getContent());
        }
        if (request.getActivityType() != null) {
            a.setActivityType(request.getActivityType());
        }
        if (request.getStartTime() != null) {
            a.setStartTime(request.getStartTime());
        }
        if (request.getEndTime() != null) {
            a.setEndTime(request.getEndTime());
        }
        if (request.getLocation() != null) {
            a.setLocation(request.getLocation());
        }
        if (request.getMaxParticipants() != null) {
            a.setMaxParticipants(request.getMaxParticipants());
        }
        if (request.getStatus() != null) {
            a.setStatus(request.getStatus());
        }
        if (request.getRewardPoints() != null) {
            a.setRewardPoints(request.getRewardPoints());
        }
        if (request.getSchoolId() != null) {
            a.setSchoolId(request.getSchoolId());
        }
        if (request.getSort() != null) {
            a.setSort(request.getSort());
        }
        if (request.getEnabled() != null) {
            a.setEnabled(request.getEnabled());
        }
        a.setUpdatedAt(Instant.now().toEpochMilli());
        activityMapper.updateById(a);
        return ActivityVO.of(a);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        Activity a = activityMapper.selectById(id);
        if (a == null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        a.setDeletedAt(Instant.now().toEpochMilli());
        a.setUpdatedAt(Instant.now().toEpochMilli());
        activityMapper.updateById(a);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int advanceStatus() {
        long now = Instant.now().toEpochMilli();
        int changed = 0;

        // ① draft → published：只推运营已开启（enabled=1）且排好期的活动。
        //    没有 enabled 这道闸，未完稿的草稿会被定时任务直接摆到用户首页。
        changed += activityMapper.update(null, Wrappers.<Activity>lambdaUpdate()
                .eq(Activity::getStatus, STATUS_DRAFT)
                .eq(Activity::getEnabled, 1)
                .isNotNull(Activity::getStartTime)
                .set(Activity::getStatus, STATUS_PUBLISHED)
                .set(Activity::getUpdatedAt, now));

        // ② published → ongoing：到开始时间且还没到结束时间
        changed += activityMapper.update(null, Wrappers.<Activity>lambdaUpdate()
                .eq(Activity::getStatus, STATUS_PUBLISHED)
                .isNotNull(Activity::getStartTime)
                .le(Activity::getStartTime, now)
                .and(w -> w.isNull(Activity::getEndTime).or().gt(Activity::getEndTime, now))
                .set(Activity::getStatus, STATUS_ONGOING)
                .set(Activity::getUpdatedAt, now));

        // ③ published/ongoing → ended：过了结束时间。
        //    published 也要收：活动周期很短时可能一轮都没扫到 ongoing 就已经结束了。
        changed += activityMapper.update(null, Wrappers.<Activity>lambdaUpdate()
                .in(Activity::getStatus, STATUS_PUBLISHED, STATUS_ONGOING)
                .isNotNull(Activity::getEndTime)
                .le(Activity::getEndTime, now)
                .set(Activity::getStatus, STATUS_ENDED)
                .set(Activity::getUpdatedAt, now));

        if (changed > 0) {
            log.info("[ACTIVITY] 状态推进：{} 条活动状态变更", changed);
        }
        return changed;
    }
}
