package yunyu.jxforum.core.post.service;

import java.util.Collection;
import java.util.List;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.core.post.dto.AdminPostFlagRequest;
import yunyu.jxforum.core.post.dto.AdminPostQuery;
import yunyu.jxforum.core.post.dto.FeedQuery;
import yunyu.jxforum.core.post.dto.PostCreateRequest;
import yunyu.jxforum.core.post.entity.Post;
import yunyu.jxforum.core.post.vo.AdminPostVO;
import yunyu.jxforum.core.post.vo.PostDetailVO;
import yunyu.jxforum.core.post.vo.PostPublishVO;
import yunyu.jxforum.core.post.vo.PostVO;
import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 帖子服务（设计文档 3.1）。
 */
public interface PostService {

    /** 发帖：内容安全双引擎校验 → 发布 / 待审 / 拦截。 */
    PostPublishVO publish(Long userId, PostCreateRequest request);

    /** 信息流：学校 + 校区 + status 分页，Redis 缓存公共部分，个性化字段读后回填。 */
    PageResult<PostVO> feed(Long userId, FeedQuery query);

    PageResult<PostVO> search(Long userId, String keyword, PageQuery query);

    /** 热榜：24h 窗口内的热门帖，Redis 缓存 30s。 */
    List<PostVO> trending(Long userId, Long campusId, int limit);

    /** 帖子详情，同时递增浏览数。 */
    PostDetailVO detail(Long userId, Long postId);

    /** 我发布的帖子（含待审/被拦截，方便作者自查）。 */
    PageResult<PostVO> myPosts(Long userId, PageQuery query);

    /** 我收藏的帖子。 */
    PageResult<PostVO> myFavorites(Long userId, PageQuery query);

    /** 我点赞过的帖子（个人中心「点赞」Tab）。 */
    PageResult<PostVO> myLiked(Long userId, PageQuery query);

    /** 我发布的帖子获赞总数（个人中心统计格，统计已发布帖子被点赞的行数）。 */
    long myEarnedLikes(Long userId);

    /** 点赞 / 取消点赞，幂等；返回操作后的点赞状态。 */
    boolean toggleLike(Long userId, Long postId, boolean like);

    /** 收藏 / 取消收藏，幂等；返回操作后的收藏状态。 */
    boolean toggleFavorite(Long userId, Long postId, boolean favorite);

    /** 作者删除自己的帖子（软删）。 */
    void deleteByAuthor(Long userId, Long postId);

    /**
     * 校验帖子可被评论/举报，返回实体。
     * <p>供评论、举报模块复用，避免各自重复写「存在 + 未删 + 已发布」的判断。
     */
    Post requireVisiblePost(Long postId);

    /** 评论数 +delta 并刷新 last_comment_at（评论模块回调）。 */
    void syncCommentCount(Long postId, int delta, Long lastCommentAt);

    /**
     * 按 ID 批量取帖子，<b>含已下架/已删除</b>的。
     * <p>举报后台要能看到被删内容的摘要，不能用 {@link #requireVisiblePost} 那套可见性过滤。
     */
    List<Post> listByIds(Collection<Long> postIds);

    /* ---------- 管理后台 ---------- */

    PageResult<AdminPostVO> adminPage(AdminPostQuery query);

    AdminPostVO adminDetail(Long postId);

    /** 后台审核：写 status + 处理人 + 原因（设计文档 6.3）。 */
    void adminUpdateStatus(Long adminId, Long postId, String status, String reason);

    /** 后台运营标记：置顶 / 精选 / 热门。 */
    void adminUpdateFlags(Long adminId, Long postId, AdminPostFlagRequest request);

    /** 论坛管理员从前台打回帖子：status=rejected，公开流隐藏，作者可见原因。 */
    void rejectPost(Long adminId, Long postId, String reason);

    /**
     * 平台撤回已发布内容（机审 / 风控自动下架，《通知系统改造方案》§5）。
     *
     * <p>与 {@link #adminUpdateStatus} 的区别是<b>不署名管理员</b>：{@code moderated_by} 留空，
     * 通知文案以"平台"身份告知作者，便于运营区分「人工处置」与「机审下架」两类申诉。
     * <p>幂等：帖子已是 blocked 态时直接返回，不重复发通知。
     */
    void recallByPlatform(Long postId, String reason);
}
