package yunyu.jxforum.core.post.controller;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.post.dto.RejectPostRequest;
import yunyu.jxforum.core.post.service.PostService;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.auth.RequireLogin;
import yunyu.jxforum.core.support.auth.RequireRole;

/**
 * 论坛管理员（campus_admin）前台操作 —— 打回帖子。
 * <p>网关映射：{@code /wechatapi/forum-admin/post/**} → {@code /api/forum-admin/post/**}。
 * <p>鉴权：{@link RequireLogin}（必须登录）+ {@link RequireRole}（role 命中 campus_admin），
 * 由 {@code ForumAdminRoleInterceptor} 校验，不依赖后台网页体系的 perms。
 */
@Tag(name = "F01-论坛管理/帖子", description = "论坛管理员从前台打回帖子")
@RestController
@RequestMapping("/api/forum-admin/post")
@RequiredArgsConstructor
@RequireLogin
@RequireRole("campus_admin")
public class ForumAdminPostController {

    private final PostService postService;

    @Operation(summary = "打回帖子",
            description = "置为 rejected：公开信息流（首页/列表）不再展示，作者本人在「我的帖子」仍可见原因并可重新编辑发布")
    @PutMapping("/{postId}/reject")
    public R<Void> reject(@CurrentUserId(required = false) Long adminId,
                          @PathVariable Long postId,
                          @Valid @RequestBody RejectPostRequest request) {
        postService.rejectPost(adminId, postId, request.getReason());
        return R.ok();
    }
}
