package yunyu.jxforum.core.post.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.post.dto.AdminPostFlagRequest;
import yunyu.jxforum.core.post.dto.AdminPostQuery;
import yunyu.jxforum.core.post.dto.AdminPostStatusRequest;
import yunyu.jxforum.core.post.dto.PlatformRecallRequest;
import yunyu.jxforum.core.post.service.PostService;
import yunyu.jxforum.core.post.vo.AdminPostVO;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.auth.RequirePermission;

/**
 * 管理后台 —— 帖子审核与运营（设计文档 6.3）。
 * <p>网关映射：{@code /adminapi/post/**} → {@code /api/admin/post/**}。
 * <p>管理员身份由 {@code AdminAuthInterceptor} 校验；{@code adminId} 用 required=false 接收，
 * 因为服务间调用可能走 {@code X-Internal-Token} 而没有用户态。
 */
@Tag(name = "A05-后台/帖子", description = "帖子检索 / 审核 / 置顶精选热门")
@RestController
@RequestMapping("/api/admin/post")
@RequiredArgsConstructor
public class AdminPostController {

    private final PostService postService;

    @Operation(summary = "帖子分页", description = "支持标题关键词、状态、内容安全状态、板块、学校校区、作者过滤")
    @RequirePermission("post:list")
    @GetMapping
    public R<PageResult<AdminPostVO>> page(@Valid AdminPostQuery query) {
        return R.ok(postService.adminPage(query));
    }

    @Operation(summary = "帖子详情（含审核详情）")
    @RequirePermission("post:list")
    @GetMapping("/{postId}")
    public R<AdminPostVO> detail(@PathVariable Long postId) {
        return R.ok(postService.adminDetail(postId));
    }

    @Operation(summary = "审核帖子", description = "写 post.status，小程序端读库即见")
    @RequirePermission("post:audit")
    @PutMapping("/{postId}/status")
    public R<Void> updateStatus(@CurrentUserId(required = false) Long adminId,
                                @PathVariable Long postId,
                                @Valid @RequestBody AdminPostStatusRequest request) {
        postService.adminUpdateStatus(adminId, postId, request.getStatus(), request.getReason());
        return R.ok();
    }

    @Operation(summary = "平台撤回", description = "机审/风控下架已发布内容：不署名管理员，作者收到的通知以「平台」身份告知")
    @RequirePermission("post:audit")
    @PutMapping("/{postId}/recall")
    public R<Void> recall(@PathVariable Long postId,
                          @Valid @RequestBody PlatformRecallRequest request) {
        postService.recallByPlatform(postId, request.getReason());
        return R.ok();
    }

    @Operation(summary = "运营标记", description = "置顶 / 精选 / 运营热门标记；自动热榜由互动分数独立计算")
    @RequirePermission("post:audit")
    @PutMapping("/{postId}/flags")
    public R<Void> updateFlags(@CurrentUserId(required = false) Long adminId,
                               @PathVariable Long postId,
                               @Valid @RequestBody AdminPostFlagRequest request) {
        postService.adminUpdateFlags(adminId, postId, request);
        return R.ok();
    }
}
