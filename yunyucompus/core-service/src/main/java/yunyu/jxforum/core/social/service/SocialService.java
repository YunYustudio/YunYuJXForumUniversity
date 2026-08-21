package yunyu.jxforum.core.social.service;

import java.util.Set;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.core.social.vo.RelationVO;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 社交关系服务：关注、拉黑。
 * <p>所有写操作幂等（唯一索引兜底），取消操作物理删除（core-service 设计文档 2.3）。
 */
public interface SocialService {

    /** 关注（重复关注视为成功）。 */
    void follow(Long userId, Long targetUserId);

    /** 取关（未关注视为成功），物理删除。 */
    void unfollow(Long userId, Long targetUserId);

    /** 拉黑（重复拉黑视为成功），同时解除双向关注。 */
    void block(Long userId, Long targetUserId);

    /** 取消拉黑（未拉黑视为成功），物理删除。 */
    void unblock(Long userId, Long targetUserId);

    /** 我关注的人。 */
    PageResult<UserBriefVO> following(Long userId, PageQuery query);

    /** 我的粉丝。 */
    PageResult<UserBriefVO> followers(Long userId, PageQuery query);

    /** 我拉黑的人。 */
    PageResult<UserBriefVO> blocked(Long userId, PageQuery query);

    /** 我与目标用户的关系；userId 为 null（游客）时只返回目标用户的关注/粉丝数。 */
    RelationVO relation(Long userId, Long targetUserId);

    /** 我关注的人的 ID 集合（关注流用；未登录返回空集）。 */
    Set<Long> followingIds(Long userId);

    /**
     * 与我互不可见的用户 ID 集合 = 我拉黑的人 ∪ 拉黑我的人。
     * <p>供帖子/评论信息流做应用层过滤（core-service 设计文档 3.1）。未登录返回空集。
     */
    Set<Long> invisibleUserIds(Long userId);

    /** 两人之间是否存在任一方向的拉黑。 */
    boolean blockedBetween(Long userIdA, Long userIdB);
}
