package yunyu.jxforum.core.comment.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.comment.dto.CommentCreateRequest;
import yunyu.jxforum.core.comment.service.CommentService;
import yunyu.jxforum.core.comment.vo.CommentVO;
import yunyu.jxforum.core.comment.vo.MyCommentVO;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.idempotent.Idempotent;

/**
 * 评论模块（小程序端，设计文档 3.2）。
 * <p>路径按文档保持「评论挂在帖子下、操作挂在评论下」两段式：
 * 写/读列表走 {@code /api/post/{id}/comment(s)}，单条操作走 {@code /api/comment/{id}/**}。
 * <p>列表为游客可读接口，登录后额外返回点赞状态与删除权限位。
 */
@Tag(name = "05-评论", description = "发评论 / 楼中楼 / 评论点赞")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @Operation(summary = "发评论", description = "parentId 为空发一级评论，非空发楼中楼；违规内容返回 BIZ_COMMENT_BLOCKED")
    @Idempotent(biz = "comment-create")
    @PostMapping("/post/{postId}/comment")
    public R<CommentVO> create(@CurrentUserId Long userId,
                               @PathVariable Long postId,
                               @Valid @RequestBody CommentCreateRequest request) {
        return R.ok(commentService.create(userId, postId, request));
    }

    @Operation(summary = "评论列表", description = "只返回一级评论，每条带最新 3 条楼中楼预览与回复总数；游客可访问")
    @GetMapping("/post/{postId}/comments")
    public R<PageResult<CommentVO>> list(@CurrentUserId(required = false) Long userId,
                                         @PathVariable Long postId,
                                         @Valid PageQuery query) {
        return R.ok(commentService.listByPost(userId, postId, query));
    }

    @Operation(summary = "楼中楼列表", description = "某条一级评论下的全部回复，按时间正序；游客可访问")
    @GetMapping("/comment/{rootId}/replies")
    public R<PageResult<CommentVO>> replies(@CurrentUserId(required = false) Long userId,
                                            @PathVariable Long rootId,
                                            @Valid PageQuery query) {
        return R.ok(commentService.replies(userId, rootId, query));
    }

    @Operation(summary = "我的评论列表", description = "个人中心「评论」Tab，我发表的评论，按时间倒序，带所属帖子标题")
    @GetMapping("/comment/mine")
    public R<PageResult<MyCommentVO>> mine(@CurrentUserId Long userId, @Valid PageQuery query) {
        return R.ok(commentService.myComments(userId, query));
    }

    @Operation(summary = "删除我的评论", description = "仅作者本人；删一级评论会连带删除其下楼中楼")
    @DeleteMapping("/comment/{commentId}")
    public R<Void> delete(@CurrentUserId Long userId, @PathVariable Long commentId) {
        commentService.deleteByAuthor(userId, commentId);
        return R.ok();
    }

    @Operation(summary = "评论点赞", description = "幂等，重复点赞返回成功")
    @PostMapping("/comment/{commentId}/like")
    public R<Boolean> like(@CurrentUserId Long userId, @PathVariable Long commentId) {
        return R.ok(commentService.toggleLike(userId, commentId, true));
    }

    @Operation(summary = "取消评论点赞", description = "幂等，物理删除点赞行")
    @DeleteMapping("/comment/{commentId}/like")
    public R<Boolean> unlike(@CurrentUserId Long userId, @PathVariable Long commentId) {
        return R.ok(commentService.toggleLike(userId, commentId, false));
    }
}
