package yunyu.jxforum.digital.admin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.admin.dto.AdminLoginRequest;
import yunyu.jxforum.digital.admin.dto.AdminPasswordChangeRequest;
import yunyu.jxforum.digital.admin.log.OperationLog;
import yunyu.jxforum.digital.admin.service.AdminAuthService;
import yunyu.jxforum.digital.admin.vo.AdminLoginVO;
import yunyu.jxforum.digital.support.auth.CurrentAdminId;

/**
 * 管理后台登录态。网关：{@code /adminapi/login} → {@code /api/admin/login}。
 * <p>{@code /api/admin/login} 在 {@code DigitalWebMvcConfig} 中排除鉴权，其余接口需携带后台 JWT。
 */
@Tag(name = "A00-后台登录", description = "管理员登录 / 身份 / 改密")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    @Operation(summary = "管理员登录")
    @OperationLog(module = "admin", action = "login", value = "管理员登录")
    @PostMapping("/login")
    public R<AdminLoginVO> login(@Valid @RequestBody AdminLoginRequest request, HttpServletRequest servletRequest) {
        return R.ok(adminAuthService.login(request, clientIp(servletRequest)));
    }

    @Operation(summary = "当前登录管理员")
    @GetMapping("/profile")
    public R<AdminLoginVO> profile(@CurrentAdminId Long adminId) {
        return R.ok(adminAuthService.profile(adminId));
    }

    @Operation(summary = "修改本人密码")
    @OperationLog(module = "admin", action = "update", value = "修改本人密码")
    @PutMapping("/password")
    public R<Void> changePassword(@CurrentAdminId Long adminId,
                                  @Valid @RequestBody AdminPasswordChangeRequest request) {
        adminAuthService.changePassword(adminId, request);
        return R.ok();
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
