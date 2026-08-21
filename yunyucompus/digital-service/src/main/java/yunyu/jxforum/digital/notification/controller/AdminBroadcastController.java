package yunyu.jxforum.digital.notification.controller;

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
import yunyu.jxforum.digital.admin.log.OperationLog;
import yunyu.jxforum.digital.notification.dto.BroadcastCreateRequest;
import yunyu.jxforum.digital.notification.dto.BroadcastUpdateRequest;
import yunyu.jxforum.digital.notification.service.BroadcastService;
import yunyu.jxforum.digital.notification.vo.BroadcastVO;
import yunyu.jxforum.digital.support.auth.CurrentAdminId;
import yunyu.jxforum.digital.support.auth.RequirePermission;

/**
 * 平台公告管理（管理后台）。网关：{@code /adminapi/notifications/broadcast/**} → {@code /api/admin/notifications/broadcast/**}。
 */
@Tag(name = "A08-公告管理", description = "平台公告 CRUD")
@RestController
@RequestMapping("/api/admin/notifications/broadcast")
@Validated
@RequiredArgsConstructor
public class AdminBroadcastController {

    private final BroadcastService broadcastService;

    @Operation(summary = "公告列表")
    @RequirePermission("broadcast:list")
    @GetMapping
    public R<PageResult<BroadcastVO>> page(@RequestParam(required = false) Integer enabled,
                                           @RequestParam(defaultValue = "1") @Min(1) int page,
                                           @RequestParam(defaultValue = "20") @Min(1) int size) {
        return R.ok(broadcastService.adminPage(page, size, enabled));
    }

    @Operation(summary = "新建公告")
    @OperationLog(module = "broadcast", action = "create", value = "新建公告")
    @RequirePermission("broadcast:edit")
    @PostMapping
    public R<BroadcastVO> create(@CurrentAdminId Long adminId,
                                 @Valid @RequestBody BroadcastCreateRequest request) {
        return R.ok(broadcastService.create(request, adminId));
    }

    @Operation(summary = "编辑公告")
    @OperationLog(module = "broadcast", action = "update", value = "编辑公告")
    @RequirePermission("broadcast:edit")
    @PutMapping("/{id}")
    public R<BroadcastVO> update(@PathVariable Long id,
                                 @Valid @RequestBody BroadcastUpdateRequest request) {
        return R.ok(broadcastService.update(id, request));
    }

    @Operation(summary = "启用 / 停用公告")
    @OperationLog(module = "broadcast", action = "update", value = "启用/停用公告")
    @RequirePermission("broadcast:edit")
    @PutMapping("/{id}/enabled")
    public R<BroadcastVO> setEnabled(@PathVariable Long id, @RequestParam boolean enabled) {
        return R.ok(broadcastService.setEnabled(id, enabled));
    }

    @Operation(summary = "删除公告（软删）")
    @OperationLog(module = "broadcast", action = "delete", value = "删除公告")
    @RequirePermission("broadcast:edit")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        broadcastService.remove(id);
        return R.ok();
    }
}
