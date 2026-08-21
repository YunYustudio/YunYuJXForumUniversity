package yunyu.jxforum.core.post.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.post.dto.PostCreateRequest;
import yunyu.jxforum.core.post.service.PostService;
import yunyu.jxforum.core.post.service.ViewHistoryService;
import yunyu.jxforum.core.post.vo.PostDetailVO;
import yunyu.jxforum.core.post.vo.PostPublishVO;
import yunyu.jxforum.core.post.vo.PostVO;
import yunyu.jxforum.core.post.vo.ViewHistoryVO;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.idempotent.Idempotent;

/**
 * 帖子模块（小程序端，设计文档 3.1）。
 * <p>网关映射：{@code /wechatapi/post/**} → {@code /api/post/**}。
 * <p>详情、热榜为游客可读接口（{@code @CurrentUserId(required = false)}），
 * 登录后额外返回点赞/收藏状态。
 */
@Tag(name = "04-帖子", description = "发帖 / 详情 / 点赞收藏 / 热榜")
@RestController
@RequestMapping("/api/post")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;
    private final ViewHistoryService viewHistoryService;

    @Operation(summary = "发帖", description = "内容安全双引擎校验：通过→发布，待审→pending，违规→BIZ_POST_BLOCKED")
    @Idempotent(biz = "post-publish")
    @PostMapping
    public R<PostPublishVO> publish(@CurrentUserId Long userId,
                                    @Valid @RequestBody PostCreateRequest request) {
        return R.ok(postService.publish(userId, request));
    }

    @Operation(summary = "热榜", description = "24h 窗口内的热门帖，Redis 缓存 30s；游客可访问")
    @GetMapping("/trending")
    public R<List<PostVO>> trending(@CurrentUserId(required = false) Long userId,
                                    @RequestParam(required = false) Long campusId,
                                    @RequestParam(defaultValue = "20") int limit) {
        return R.ok(postService.trending(userId, campusId, limit));
    }

    @Operation(summary = "我发布的帖子", description = "含待审/被拦截，方便作者自查")
    @GetMapping("/mine")
    public R<PageResult<PostVO>> mine(@CurrentUserId Long userId, @Valid PageQuery query) {
        return R.ok(postService.myPosts(userId, query));
    }

    @Operation(summary = "我收藏的帖子")
    @GetMapping("/favorites")
    public R<PageResult<PostVO>> favorites(@CurrentUserId Long userId, @Valid PageQuery query) {
        return R.ok(postService.myFavorites(userId, query));
    }

    @Operation(summary = "搜索帖子", description = "按标题、正文和作者昵称全文关键词匹配，返回已发布帖子")
    @GetMapping("/search")
    public R<PageResult<PostVO>> search(@CurrentUserId(required = false) Long userId,
                                        @RequestParam String keyword, @Valid PageQuery query) {
        return R.ok(postService.search(userId, keyword, query));
    }

    @Operation(summary = "我点赞过的帖子", description = "个人中心「点赞」Tab，按点赞时间倒序")
    @GetMapping("/liked")
    public R<PageResult<PostVO>> liked(@CurrentUserId Long userId, @Valid PageQuery query) {
        return R.ok(postService.myLiked(userId, query));
    }

    @Operation(summary = "我发布的帖子获赞总数", description = "统计我所有已发布帖子被点赞的行数，供个人中心统计格使用")
    @GetMapping("/earned-likes")
    public R<Long> earnedLikes(@CurrentUserId Long userId) {
        return R.ok(postService.myEarnedLikes(userId));
    }

    @Operation(summary = "最近浏览", description = "当前用户最近 24 小时内浏览的帖子，按最近浏览倒序")
    @GetMapping("/view-history")
    public R<List<ViewHistoryVO>> viewHistory(@CurrentUserId Long userId,
                                               @RequestParam(defaultValue = "50") int limit) {
        return R.ok(viewHistoryService.recentByUser(userId, limit));
    }

    @Operation(summary = "帖子详情", description = "详情 + 作者摘要 + 点赞收藏状态；游客可访问")
    @GetMapping("/{postId}")
    public R<PostDetailVO> detail(@CurrentUserId(required = false) Long userId,
                                  @PathVariable Long postId) {
        return R.ok(postService.detail(userId, postId));
    }

    @Operation(summary = "点赞", description = "幂等，重复点赞返回成功")
    @PostMapping("/{postId}/like")
    public R<Boolean> like(@CurrentUserId Long userId, @PathVariable Long postId) {
        return R.ok(postService.toggleLike(userId, postId, true));
    }

    @Operation(summary = "取消点赞", description = "幂等，物理删除点赞行")
    @DeleteMapping("/{postId}/like")
    public R<Boolean> unlike(@CurrentUserId Long userId, @PathVariable Long postId) {
        return R.ok(postService.toggleLike(userId, postId, false));
    }

    @Operation(summary = "收藏", description = "幂等")
    @PostMapping("/{postId}/favorite")
    public R<Boolean> favorite(@CurrentUserId Long userId, @PathVariable Long postId) {
        return R.ok(postService.toggleFavorite(userId, postId, true));
    }

    @Operation(summary = "取消收藏", description = "幂等，物理删除收藏行")
    @DeleteMapping("/{postId}/favorite")
    public R<Boolean> unfavorite(@CurrentUserId Long userId, @PathVariable Long postId) {
        return R.ok(postService.toggleFavorite(userId, postId, false));
    }

    @Operation(summary = "删除我的帖子", description = "仅作者本人，软删除")
    @DeleteMapping("/{postId}")
    public R<Void> delete(@CurrentUserId Long userId, @PathVariable Long postId) {
        postService.deleteByAuthor(userId, postId);
        return R.ok();
    }
}
