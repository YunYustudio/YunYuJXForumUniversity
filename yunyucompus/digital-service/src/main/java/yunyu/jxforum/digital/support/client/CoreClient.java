package yunyu.jxforum.digital.support.client;

import java.util.Collection;
import java.util.List;

import yunyu.jxforum.digital.push.feed.client.CorePostDetail;
import yunyu.jxforum.digital.push.feed.client.CoreSchoolTree;

/**
 * digital → core 的内部调用（帖子推送数据 / 用户 openid / 学校树）。
 * <p>为什么不直接读 core 库：两库物理隔离、各自最小权限账号，跨库 join 会把两个服务的表结构焊死。
 * 走内部 HTTP 后，core 表结构变更只需维护它自己的内部接口契约。
 * <p>所有方法<b>失败不抛异常</b>，返回空值/0 —— 推送是旁路能力，不该因为 core 抖动而把定时任务打挂。
 */
public interface CoreClient {

    /** 待推送帖子列表；core 不可达时返回空列表。 */
    List<CorePostView> pendingPushPosts(int limit, Long sinceAt);

    /** 单帖推送摘要；不存在或调用失败返回 null。 */
    CorePostView postPushDetail(Long postId);

    /** 回写已推送标记，返回受影响行数；失败返回 0。 */
    int markPostsPushed(Collection<Long> postIds);

    /** 查用户 openid（被禁用账号会失败，返回 null，天然阻断给封号用户推消息）。 */
    String openIdOf(Long userId);

    /** 学校校区四层树（桌面推送助手绑定群用）；core 不可达时返回空列表。 */
    List<CoreSchoolTree> schoolTree();

    /** 帖子完整详情（桌面推送助手「已推送」页用）；不存在或调用失败返回 null。 */
    CorePostDetail postDetail(Long postId);
}
