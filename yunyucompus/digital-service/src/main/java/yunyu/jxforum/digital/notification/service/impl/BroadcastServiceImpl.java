package yunyu.jxforum.digital.notification.service.impl;

import java.time.Instant;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.digital.notification.dto.BroadcastCreateRequest;
import yunyu.jxforum.digital.notification.dto.BroadcastUpdateRequest;
import yunyu.jxforum.digital.notification.entity.NotificationBroadcast;
import yunyu.jxforum.digital.notification.mapper.NotificationBroadcastMapper;
import yunyu.jxforum.digital.notification.service.BroadcastService;
import yunyu.jxforum.digital.notification.vo.BroadcastVO;

/**
 * 公告服务（后台 CRUD + 小程序端按 scope 可见列表）。
 *
 * <p>可见性规则：全局公告（school_id / campus_id 均空）所有人可见；
 * 定向公告按「(school_id IS NULL OR school_id=?) AND (campus_id IS NULL OR campus_id=?)」命中。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BroadcastServiceImpl implements BroadcastService {

    private final NotificationBroadcastMapper mapper;

    @Override
    public PageResult<BroadcastVO> adminPage(int page, int size, Integer enabled) {
        Page<NotificationBroadcast> p = mapper.selectPage(Page.of(page, size),
                Wrappers.<NotificationBroadcast>lambdaQuery()
                        .isNull(NotificationBroadcast::getDeletedAt)
                        .eq(enabled != null, NotificationBroadcast::getEnabled, enabled)
                        .orderByDesc(NotificationBroadcast::getCreatedAt));
        return PageResult.of(p.getRecords().stream().map(BroadcastVO::of).toList(),
                p.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BroadcastVO create(BroadcastCreateRequest request, Long operatorId) {
        NotificationBroadcast b = new NotificationBroadcast();
        b.setTitle(request.getTitle());
        b.setContent(request.getContent());
        b.setEnabled(toInt(request.getEnabled()));
        b.setSchoolId(request.getSchoolId());
        b.setCampusId(request.getCampusId());
        long now = Instant.now().toEpochMilli();
        b.setCreatedAt(now);
        b.setUpdatedAt(now);
        mapper.insert(b);
        log.info("[BROADCAST] 创建公告 id={} operator={} scope=school:{},campus:{}",
                b.getId(), operatorId, request.getSchoolId(), request.getCampusId());
        return BroadcastVO.of(b);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BroadcastVO update(Long id, BroadcastUpdateRequest request) {
        NotificationBroadcast b = getExisting(id);
        if (request.getTitle() != null) {
            b.setTitle(request.getTitle());
        }
        if (request.getContent() != null) {
            b.setContent(request.getContent());
        }
        if (request.getEnabled() != null) {
            b.setEnabled(request.getEnabled() ? 1 : 0);
        }
        if (request.getSchoolId() != null) {
            b.setSchoolId(request.getSchoolId());
        }
        if (request.getCampusId() != null) {
            b.setCampusId(request.getCampusId());
        }
        b.setUpdatedAt(Instant.now().toEpochMilli());
        mapper.updateById(b);
        return BroadcastVO.of(b);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        NotificationBroadcast b = getExisting(id);
        b.setDeletedAt(Instant.now().toEpochMilli());
        mapper.updateById(b);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BroadcastVO setEnabled(Long id, boolean enabled) {
        NotificationBroadcast b = getExisting(id);
        b.setEnabled(enabled ? 1 : 0);
        b.setUpdatedAt(Instant.now().toEpochMilli());
        mapper.updateById(b);
        return BroadcastVO.of(b);
    }

    @Override
    public PageResult<BroadcastVO> visibleList(Long schoolId, Long campusId, int page, int size) {
        Page<NotificationBroadcast> p = mapper.selectPage(Page.of(page, size),
                Wrappers.<NotificationBroadcast>lambdaQuery()
                        .isNull(NotificationBroadcast::getDeletedAt)
                        .eq(NotificationBroadcast::getEnabled, 1)
                        .and(w -> w.isNull(NotificationBroadcast::getSchoolId)
                                .or().eq(schoolId != null, NotificationBroadcast::getSchoolId, schoolId))
                        .and(w -> w.isNull(NotificationBroadcast::getCampusId)
                                .or().eq(campusId != null, NotificationBroadcast::getCampusId, campusId))
                        .orderByDesc(NotificationBroadcast::getCreatedAt));
        return PageResult.of(p.getRecords().stream().map(BroadcastVO::of).toList(),
                p.getTotal(), page, size);
    }

    private NotificationBroadcast getExisting(Long id) {
        NotificationBroadcast b = mapper.selectById(id);
        if (b == null || b.getDeletedAt() != null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        return b;
    }

    private int toInt(Boolean b) {
        return b != null && b ? 1 : 0;
    }
}
