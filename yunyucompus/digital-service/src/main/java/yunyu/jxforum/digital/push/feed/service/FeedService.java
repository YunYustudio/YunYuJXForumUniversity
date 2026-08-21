package yunyu.jxforum.digital.push.feed.service;

import java.util.List;
import java.util.Map;

import yunyu.jxforum.digital.push.feed.dto.FeedGroupSyncReq;
import yunyu.jxforum.digital.push.feed.dto.FeedPushLogReq;
import yunyu.jxforum.digital.push.feed.vo.FeedCustomGroupsVO;
import yunyu.jxforum.digital.push.feed.vo.FeedPostDetail;
import yunyu.jxforum.digital.push.feed.vo.FeedPostVO;
import yunyu.jxforum.digital.push.feed.vo.FeedPushedGroupsVO;
import yunyu.jxforum.digital.push.feed.vo.FeedSchoolListVO;
import yunyu.jxforum.digital.push.feed.vo.FeedSyncResultVO;

/**
 * 桌面推送助手（Python 端）后端协调层。
 * <p>复用的存储与现有企微服务端推送完全一致：{@code wecom_push_group_binding}（群绑定 + 水位线）、
 * {@code wecom_push_log}（去重流水）、core 帖子表（{@code wecom_pushed} 标记）。
 * 与服务端定时推送的区别仅在"谁拉帖"——这里是桌面助手拉，服务端定时任务也拉，两者共享去重流水互不冲突。
 */
public interface FeedService {

    /** 学校/校区树（绑定群下拉用）。 */
    FeedSchoolListVO schoolList();

    /** 帖子完整详情。 */
    FeedPostDetail postDetail(Long postId);

    /** 未推送最新帖（wecom_pushed=0 且已发布审核通过）。 */
    List<FeedPostVO> latest(int limit, String scope);

    /** 某群待推帖（按群绑定学校/校区 + 水位线 + 去重过滤）。 */
    List<FeedPostVO> latestForChat(String chatId, String channel, Long schoolId, Long campusId, int limit);

    /** 自定义群绑定列表（includeEmpty=false 时附待推总数）。 */
    FeedCustomGroupsVO customGroups(boolean includeEmpty);

    /** 群绑定水位线同步（upsert）。 */
    FeedSyncResultVO syncBindings(List<FeedGroupSyncReq> groups);

    /** 已推送帖（流水 success/error 去重后的帖子）。 */
    List<FeedPostVO> pushed(int limit);

    /** 查询帖子已推送到的群。 */
    FeedPushedGroupsVO pushedGroups(List<Long> postIds, String channel);

    /** 回写单条推送流水。 */
    boolean recordPushLog(FeedPushLogReq req);

    /** 回写已推送标记（幂等）。 */
    int markPushed(List<Long> postIds);
}
