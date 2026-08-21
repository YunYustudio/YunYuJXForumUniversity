package yunyu.jxforum.core.social.service.impl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.social.entity.UserBlock;
import yunyu.jxforum.core.social.entity.UserFollow;
import yunyu.jxforum.core.social.mapper.UserBlockMapper;
import yunyu.jxforum.core.social.mapper.UserFollowMapper;
import yunyu.jxforum.core.social.service.SocialService;
import yunyu.jxforum.core.social.vo.RelationVO;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 社交关系服务实现。
 * <p>幂等策略：先查后插 + 捕获唯一索引冲突（并发下的兜底），取消操作直接物理 delete，
 * 影响 0 行同样返回成功——接口语义是「最终状态」而不是「本次是否真的改了数据」。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SocialServiceImpl implements SocialService {

    private final UserFollowMapper userFollowMapper;
    private final UserBlockMapper userBlockMapper;
    private final UserService userService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void follow(Long userId, Long targetUserId) {
        requireDifferent(userId, targetUserId, "不能关注自己");
        userService.requireActiveUser(targetUserId);
        // 存在任一方向的拉黑时不允许建立关注关系（设计文档 2.3：拉黑后双方互动内容互不可见）
        if (blockedBetween(userId, targetUserId)) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "存在拉黑关系，无法关注");
        }
        if (isFollowing(userId, targetUserId)) {
            return;
        }
        UserFollow follow = new UserFollow();
        follow.setFollowerId(userId);
        follow.setFollowingId(targetUserId);
        try {
            userFollowMapper.insert(follow);
        } catch (DuplicateKeyException e) {
            // 并发重复提交，唯一索引兜底，视为成功
            log.debug("[SOCIAL] 重复关注被唯一索引拦截 follower={} following={}", userId, targetUserId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unfollow(Long userId, Long targetUserId) {
        requireDifferent(userId, targetUserId, "不能取关自己");
        userFollowMapper.delete(Wrappers.<UserFollow>lambdaQuery()
                .eq(UserFollow::getFollowerId, userId)
                .eq(UserFollow::getFollowingId, targetUserId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void block(Long userId, Long targetUserId) {
        requireDifferent(userId, targetUserId, "不能拉黑自己");
        userService.requireActiveUser(targetUserId);
        if (!isBlocking(userId, targetUserId)) {
            UserBlock block = new UserBlock();
            block.setBlockerId(userId);
            block.setBlockedId(targetUserId);
            try {
                userBlockMapper.insert(block);
            } catch (DuplicateKeyException e) {
                log.debug("[SOCIAL] 重复拉黑被唯一索引拦截 blocker={} blocked={}", userId, targetUserId);
            }
        }
        // 拉黑即断开双向关注，否则关注流仍会互相出现
        userFollowMapper.delete(Wrappers.<UserFollow>lambdaQuery()
                .eq(UserFollow::getFollowerId, userId)
                .eq(UserFollow::getFollowingId, targetUserId));
        userFollowMapper.delete(Wrappers.<UserFollow>lambdaQuery()
                .eq(UserFollow::getFollowerId, targetUserId)
                .eq(UserFollow::getFollowingId, userId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unblock(Long userId, Long targetUserId) {
        requireDifferent(userId, targetUserId, "不能对自己操作");
        userBlockMapper.delete(Wrappers.<UserBlock>lambdaQuery()
                .eq(UserBlock::getBlockerId, userId)
                .eq(UserBlock::getBlockedId, targetUserId));
    }

    @Override
    public PageResult<UserBriefVO> following(Long userId, PageQuery query) {
        Page<UserFollow> page = userFollowMapper.selectPage(
                Page.of(query.getPage(), query.getSize()),
                Wrappers.<UserFollow>lambdaQuery()
                        .eq(UserFollow::getFollowerId, userId)
                        .orderByDesc(UserFollow::getId));
        List<Long> ids = page.getRecords().stream().map(UserFollow::getFollowingId).toList();
        return PageResult.of(toBriefList(ids), page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public PageResult<UserBriefVO> followers(Long userId, PageQuery query) {
        Page<UserFollow> page = userFollowMapper.selectPage(
                Page.of(query.getPage(), query.getSize()),
                Wrappers.<UserFollow>lambdaQuery()
                        .eq(UserFollow::getFollowingId, userId)
                        .orderByDesc(UserFollow::getId));
        List<Long> ids = page.getRecords().stream().map(UserFollow::getFollowerId).toList();
        return PageResult.of(toBriefList(ids), page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public PageResult<UserBriefVO> blocked(Long userId, PageQuery query) {
        Page<UserBlock> page = userBlockMapper.selectPage(
                Page.of(query.getPage(), query.getSize()),
                Wrappers.<UserBlock>lambdaQuery()
                        .eq(UserBlock::getBlockerId, userId)
                        .orderByDesc(UserBlock::getId));
        List<Long> ids = page.getRecords().stream().map(UserBlock::getBlockedId).toList();
        return PageResult.of(toBriefList(ids), page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public RelationVO relation(Long userId, Long targetUserId) {
        if (targetUserId == null) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "目标用户不能为空");
        }
        RelationVO vo = new RelationVO();
        vo.setTargetUserId(targetUserId);
        vo.setFollowingCount(userFollowMapper.selectCount(Wrappers.<UserFollow>lambdaQuery()
                .eq(UserFollow::getFollowerId, targetUserId)));
        vo.setFollowerCount(userFollowMapper.selectCount(Wrappers.<UserFollow>lambdaQuery()
                .eq(UserFollow::getFollowingId, targetUserId)));
        if (userId == null || Objects.equals(userId, targetUserId)) {
            return vo;
        }
        vo.setFollowing(isFollowing(userId, targetUserId));
        vo.setFollowedByTarget(isFollowing(targetUserId, userId));
        vo.setMutual(vo.isFollowing() && vo.isFollowedByTarget());
        vo.setBlocking(isBlocking(userId, targetUserId));
        vo.setBlockedByTarget(isBlocking(targetUserId, userId));
        return vo;
    }

    @Override
    public Set<Long> followingIds(Long userId) {
        if (userId == null) {
            return Set.of();
        }
        List<UserFollow> rows = userFollowMapper.selectList(Wrappers.<UserFollow>lambdaQuery()
                .select(UserFollow::getFollowingId)
                .eq(UserFollow::getFollowerId, userId));
        Set<Long> ids = new LinkedHashSet<>(rows.size());
        rows.forEach(row -> ids.add(row.getFollowingId()));
        return ids;
    }

    @Override
    public Set<Long> invisibleUserIds(Long userId) {
        if (userId == null) {
            return Set.of();
        }
        List<UserBlock> rows = userBlockMapper.selectList(Wrappers.<UserBlock>lambdaQuery()
                .eq(UserBlock::getBlockerId, userId)
                .or()
                .eq(UserBlock::getBlockedId, userId));
        Set<Long> ids = new HashSet<>(rows.size());
        for (UserBlock row : rows) {
            ids.add(Objects.equals(row.getBlockerId(), userId) ? row.getBlockedId() : row.getBlockerId());
        }
        return ids;
    }

    @Override
    public boolean blockedBetween(Long userIdA, Long userIdB) {
        if (userIdA == null || userIdB == null) {
            return false;
        }
        return userBlockMapper.selectCount(Wrappers.<UserBlock>lambdaQuery()
                .and(w -> w.eq(UserBlock::getBlockerId, userIdA).eq(UserBlock::getBlockedId, userIdB))
                .or(w -> w.eq(UserBlock::getBlockerId, userIdB).eq(UserBlock::getBlockedId, userIdA))) > 0;
    }

    /* ================= 内部方法 ================= */

    private boolean isFollowing(Long followerId, Long followingId) {
        return userFollowMapper.selectCount(Wrappers.<UserFollow>lambdaQuery()
                .eq(UserFollow::getFollowerId, followerId)
                .eq(UserFollow::getFollowingId, followingId)) > 0;
    }

    private boolean isBlocking(Long blockerId, Long blockedId) {
        return userBlockMapper.selectCount(Wrappers.<UserBlock>lambdaQuery()
                .eq(UserBlock::getBlockerId, blockerId)
                .eq(UserBlock::getBlockedId, blockedId)) > 0;
    }

    /** 批量取用户摘要并保持关注顺序，避免逐条查库（N+1）。 */
    private List<UserBriefVO> toBriefList(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        Map<Long, UserBriefVO> briefMap = userService.briefMap(userIds);
        List<UserBriefVO> list = new ArrayList<>(userIds.size());
        for (Long id : userIds) {
            UserBriefVO brief = briefMap.get(id);
            if (brief != null) {
                list.add(brief);
            }
        }
        return list;
    }

    private void requireDifferent(Long userId, Long targetUserId, String message) {
        if (targetUserId == null) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "目标用户不能为空");
        }
        if (Objects.equals(userId, targetUserId)) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, message);
        }
    }
}
