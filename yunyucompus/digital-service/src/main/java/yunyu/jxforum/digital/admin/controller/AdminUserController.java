package yunyu.jxforum.digital.admin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.admin.dto.AdminUserCreateRequest;
import yunyu.jxforum.digital.admin.dto.AdminUserUpdateRequest;
import yunyu.jxforum.digital.admin.log.OperationLog;
import yunyu.jxforum.digital.admin.service.AdminUserService;
import yunyu.jxforum.digital.admin.vo.AdminUserVO;
import yunyu.jxforum.digital.support.auth.CurrentAdminId;
import yunyu.jxforum.digital.support.auth.CurrentAdminRole;
import yunyu.jxforum.digital.support.auth.RequirePermission;

/**
 * 管理员账号管理。网关：{@code /adminapi/users/**} → {@code /api/admin/users/**}。
 */
@Tag(name = "A09-管理员管理", description = "后台账号 CRUD")
@RestController
@RequestMapping("/api/admin/users")
@Validated
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;

    @Operation(summary = "管理员分页")
    @RequirePermission("admin:list")
    @GetMapping
    public R<PageResult<AdminUserVO>> page(@RequestParam(defaultValue = "1") @Min(1) int page,
                                           @RequestParam(defaultValue = "20") @Min(1) int size,
                                           @RequestParam(required = false) Long id,
                                           @RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String status) {
        return R.ok(adminUserService.page(page, size, id, keyword, status));
    }

    @Operation(summary = "管理员详情")
    @RequirePermission("admin:list")
    @GetMapping("/{id}")
    public R<AdminUserVO> detail(@PathVariable Long id) {
        return R.ok(adminUserService.detail(id));
    }

    @Operation(summary = "新建管理员")
    @OperationLog(module = "admin-user", action = "create", value = "新建管理员")
    @RequirePermission("admin:edit")
    @PostMapping
    public R<AdminUserVO> create(@Valid @RequestBody AdminUserCreateRequest request,
                                @CurrentAdminRole String operatorRoleKey) {
        return R.ok(adminUserService.create(request, operatorRoleKey));
    }

    @Operation(summary = "编辑管理员")
    @OperationLog(module = "admin-user", action = "update", value = "编辑管理员")
    @RequirePermission("admin:edit")
    @PutMapping("/{id}")
    public R<AdminUserVO> update(@PathVariable Long id, @Valid @RequestBody AdminUserUpdateRequest request,
                                @CurrentAdminRole String operatorRoleKey) {
        return R.ok(adminUserService.update(id, request, operatorRoleKey));
    }

    @Operation(summary = "删除管理员（软删）")
    @OperationLog(module = "admin-user", action = "delete", value = "删除管理员")
    @RequirePermission("admin:edit")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id, @CurrentAdminId Long operatorId,
                         @CurrentAdminRole String operatorRoleKey) {
        adminUserService.remove(id, operatorId, operatorRoleKey);
        return R.ok();
    }
}
