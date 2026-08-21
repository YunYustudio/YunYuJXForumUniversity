package yunyu.jxforum.core.post.service;

import java.util.Collection;
import java.util.List;

import yunyu.jxforum.core.post.vo.PostDetailVO;
import yunyu.jxforum.core.post.vo.PostPushVO;

/**
 * 帖子推送支撑服务（仅服务于 digital-service 的企微推送链路）。
 * <p>core 是帖子的唯一数据源，digital 通过内部 HTTP 拉取待推列表并回写标记，
 * 双方都不做跨库 join（《ARCHITECTURE.md》"跨库查询一律应用层二次查询"）。
 */
public interface PostPushService {

    /**
     * 待推送帖子（{@code wecom_pushed=0} 且已发布、审核通过），按创建时间正序，最多 {@code limit} 条。
     *
     * @param sinceAt 可选，只取该时间之后创建的帖子（配合群绑定水位线粗过滤，减少无效传输）
     */
    List<PostPushVO> pendingPush(Integer limit, Long sinceAt);

    /** 单帖推送摘要，帖子不存在/已删除返回 null（补推场景由调用方决定是否报错）。 */
    PostPushVO pushDetail(Long postId);

    /**
     * 帖子完整详情（桌面推送助手「已推送」页用）。
     * <p>经内部接口暴露，携带 {@code X-Internal-Token}；复用公开 {@code PostService.detail} 但游客视角（不回填登录态）。
     */
    PostDetailVO detail(Long postId);

    /**
     * 批量标记已推送（{@code wecom_pushed=1} + {@code wecom_pushed_at}）。
     * <p>幂等：重复标记同样返回受影响行数，不抛异常。
     */
    int markPushed(Collection<Long> postIds);
}
