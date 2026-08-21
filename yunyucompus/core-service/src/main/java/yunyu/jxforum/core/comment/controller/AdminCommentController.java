package yunyu.jxforum.core.comment.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.comment.dto.AdminCommentDeleteRequest;
import yunyu.jxforum.core.comment.dto.AdminCommentQuery;
import yunyu.jxforum.core.comment.service.CommentService;
import yunyu.jxforum.core.comment.vo.AdminCommentVO;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.auth.RequirePermission;

/**
 * 管理后台 —— 评论治理（设计文档 3.2「删评论：作者或管理员」）。
 * <p>网关映射：{@code /adminapi/comment/**} → {@code /api/admin/comment/**}。
 */
@Tag(name = "A06-后台/评论", description = "评论检索 / 删除")
@RestController
@RequestMapping("/api/admin/comment")
@RequiredArgsConstructor
public class AdminCommentController {

    private final CommentService commentService;

    @Operation(summary = "评论分页", description = "支持内容关键词、帖子、作者、状态、内容安全状态过滤；已删评论仍可查到")
    @RequirePermission("comment:list")
    @GetMapping
    public R<PageResult<AdminCommentVO>> page(@Valid AdminCommentQuery query) {
        return R.ok(commentService.adminPage(query));
    }

    @Operation(summary = "删除评论", description = "记录处理人与原因；删一级评论会连带删除其下楼中楼")
    @RequirePermission("comment:audit")
    @DeleteMapping("/{commentId}")
    public R<Void> delete(@CurrentUserId(required = false) Long adminId,
                          @PathVariable Long commentId,
                          @RequestBody(required = false) AdminCommentDeleteRequest request) {
        commentService.adminDelete(adminId, commentId, request == null ? null : request.getReason());
        return R.ok();
    }
}
