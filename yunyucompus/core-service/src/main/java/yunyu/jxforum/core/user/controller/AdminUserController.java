package yunyu.jxforum.core.user.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
import yunyu.jxforum.core.user.dto.AdminUserCreateRequest;
import yunyu.jxforum.core.user.dto.AdminUserQuery;
import yunyu.jxforum.core.user.dto.UpdateProfileRequest;
import yunyu.jxforum.core.user.dto.UpdateUserRoleRequest;
import yunyu.jxforum.core.user.dto.UpdateUserStatusRequest;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.AdminUserVO;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.auth.RequirePermission;

/**
 * 管理后台 —— 论坛用户。
 * <p>网关映射：{@code /adminapi/forum-users/**} → {@code /api/admin/forum-users/**}。
 * <p>管理员身份由 {@code AdminAuthInterceptor} 统一校验。
 */
@Tag(name = "A01-后台/论坛用户", description = "用户检索 / 详情 / 禁用启用")
@RestController
@RequestMapping("/api/admin/forum-users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @Operation(summary = "论坛用户分页", description = "支持昵称/手机号关键词、状态、学校校区过滤")
    @RequirePermission("user:list")
    @GetMapping
    public R<PageResult<AdminUserVO>> page(@Valid AdminUserQuery query) {
        return R.ok(userService.adminPage(query));
    }

    @Operation(summary = "论坛用户详情")
    @RequirePermission("user:list")
    @GetMapping("/{userId}")
    public R<AdminUserVO> detail(@PathVariable Long userId) {
        return R.ok(userService.adminDetail(userId));
    }

    @Operation(summary = "新增论坛用户", description = "后台手动建档，占位 openId 不参与微信登录")
    @RequirePermission("user:create")
    @PostMapping
    public R<AdminUserVO> create(@Valid @RequestBody AdminUserCreateRequest request) {
        return R.ok(userService.adminCreate(request));
    }

    @Operation(summary = "编辑论坛用户资料", description = "只更新传入的非 null 字段，可编辑任意状态用户")
    @RequirePermission("user:edit")
    @PutMapping("/{userId}")
    public R<AdminUserVO> update(@PathVariable Long userId,
                                 @Valid @RequestBody UpdateProfileRequest request) {
        return R.ok(userService.adminUpdate(userId, request));
    }

    @Operation(summary = "删除论坛用户", description = "软删：用户主表与资料表 deleted_at 置位")
    @RequirePermission("user:delete")
    @DeleteMapping("/{userId}")
    public R<Void> remove(@PathVariable Long userId, @CurrentUserId Long operatorId) {
        userService.adminRemove(userId, operatorId);
        return R.ok();
    }

    @Operation(summary = "变更用户状态", description = "active 正常 / disabled 停用 / banned 封禁")
    @RequirePermission("user:ban")
    @PutMapping("/{userId}/status")
    public R<Void> updateStatus(@PathVariable Long userId,
                                @Valid @RequestBody UpdateUserStatusRequest request) {
        userService.adminUpdateStatus(userId, request.getStatus(), request.getReason());
        return R.ok();
    }

    @Operation(summary = "授权/撤销论坛管理员", description = "role=user 普通用户 / campus_admin 论坛管理员")
    @RequirePermission("user:role")
    @PutMapping("/{userId}/role")
    public R<Void> updateRole(@CurrentUserId Long operatorId,
                              @PathVariable Long userId,
                              @Valid @RequestBody UpdateUserRoleRequest request) {
        userService.adminUpdateRole(operatorId, userId, request.getRole(), request.getReason());
        return R.ok();
    }
}
