package yunyu.jxforum.digital.sysconfig.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.admin.log.OperationLog;
import yunyu.jxforum.digital.sysconfig.dto.SysConfigUpdateRequest;
import yunyu.jxforum.digital.sysconfig.service.SysConfigService;
import yunyu.jxforum.digital.sysconfig.vo.SysConfigAdminVO;
import yunyu.jxforum.digital.sysconfig.vo.SysConfigPublicVO;
import yunyu.jxforum.digital.support.auth.RequirePermission;

/**
 * 系统配置。
 * <p>公开：{@code GET /api/config}；内部（core 经 Redis 读）：{@code GET /api/internal/config}；
 * 后台维护：{@code PUT /api/admin/config}（AdminAuthInterceptor 校验 JWT + {@link RequirePermission}）。
 */
@Tag(name = "C01-系统配置", description = "公开配置 / 内部配置 / 后台维护")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SysConfigController {

    private final SysConfigService sysConfigService;

    @Operation(summary = "公开系统配置", description = "用户端只读子集（压缩开关 / 维护状态等）")
    @GetMapping("/config")
    public R<SysConfigPublicVO> config() {
        return R.ok(sysConfigService.publicConfig());
    }

    @Operation(summary = "内部系统配置", description = "非密钥字段，供内部服务读取；支付密钥仅以 AES 密文经 Redis 分发")
    @GetMapping("/internal/config")
    public R<java.util.Map<String, Object>> internalConfig() {
        return R.ok(sysConfigService.internalConfig());
    }

    @Operation(summary = "维护系统配置", description = "更新 DB + 刷新 Redis 缓存")
    @OperationLog(module = "sysconfig", action = "update", value = "维护系统配置")
    @RequirePermission("config:edit")
    @PutMapping("/admin/config")
    public R<Void> update(@Valid @RequestBody SysConfigUpdateRequest request) {
        sysConfigService.adminUpdate(request);
        return R.ok();
    }

    @Operation(summary = "后台系统配置", description = "管理端可运维字段；密钥只返回是否已配置")
    @RequirePermission("config:view")
    @GetMapping("/admin/config")
    public R<SysConfigAdminVO> adminConfig() {
        return R.ok(sysConfigService.adminConfig());
    }
}
