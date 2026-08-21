package yunyu.jxforum.digital.admin.controller;

import java.util.List;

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
import yunyu.jxforum.digital.admin.dto.AdminRoleCreateRequest;
import yunyu.jxforum.digital.admin.dto.AdminRoleUpdateRequest;
import yunyu.jxforum.digital.admin.log.OperationLog;
import yunyu.jxforum.digital.admin.service.AdminRoleService;
import yunyu.jxforum.digital.admin.vo.AdminRoleVO;
import yunyu.jxforum.digital.admin.support.AdminPermissionCatalog;
import yunyu.jxforum.digital.admin.vo.AdminPermissionOptionVO;
import yunyu.jxforum.digital.support.auth.CurrentAdminRole;
import yunyu.jxforum.digital.support.auth.RequirePermission;

/**
 * 角色权限管理。网关：{@code /adminapi/roles/**} → {@code /api/admin/roles/**}。
 */
@Tag(name = "A08-角色权限", description = "RBAC 角色与权限菜单")
@RestController
@RequestMapping("/api/admin/roles")
@Validated
@RequiredArgsConstructor
public class AdminRoleController {

    private final AdminRoleService adminRoleService;

    @Operation(summary = "权限中文目录")
    @RequirePermission("role:list")
    @GetMapping("/permission-options")
    public R<List<AdminPermissionOptionVO>> permissionOptions() {
        return R.ok(AdminPermissionCatalog.options());
    }

    @Operation(summary = "角色分页")
    @RequirePermission("role:list")
    @GetMapping
    public R<PageResult<AdminRoleVO>> page(@RequestParam(defaultValue = "1") @Min(1) int page,
                                           @RequestParam(defaultValue = "20") @Min(1) int size,
                                           @RequestParam(required = false) String status) {
        return R.ok(adminRoleService.page(page, size, status));
    }

    @Operation(summary = "启用角色下拉")
    @RequirePermission("role:list")
    @GetMapping("/options")
    public R<List<AdminRoleVO>> options(@CurrentAdminRole String operatorRoleKey) {
        return R.ok(adminRoleService.options(operatorRoleKey));
    }

    @Operation(summary = "角色详情")
    @RequirePermission("role:list")
    @GetMapping("/{id}")
    public R<AdminRoleVO> detail(@PathVariable Long id) {
        return R.ok(adminRoleService.detail(id));
    }

    @Operation(summary = "新建角色")
    @OperationLog(module = "role", action = "create", value = "新建角色")
    @RequirePermission("role:edit")
    @PostMapping
    public R<AdminRoleVO> create(@Valid @RequestBody AdminRoleCreateRequest request) {
        return R.ok(adminRoleService.create(request));
    }

    @Operation(summary = "编辑角色")
    @OperationLog(module = "role", action = "update", value = "编辑角色")
    @RequirePermission("role:edit")
    @PutMapping("/{id}")
    public R<AdminRoleVO> update(@PathVariable Long id, @Valid @RequestBody AdminRoleUpdateRequest request) {
        return R.ok(adminRoleService.update(id, request));
    }

    @Operation(summary = "删除角色（软删）")
    @OperationLog(module = "role", action = "delete", value = "删除角色")
    @RequirePermission("role:edit")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        adminRoleService.remove(id);
        return R.ok();
    }
}
