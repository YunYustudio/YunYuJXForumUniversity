package yunyu.jxforum.core.user.controller;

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
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.idempotent.Idempotent;
import yunyu.jxforum.core.user.dto.LoginRequest;
import yunyu.jxforum.core.user.dto.SwitchCampusRequest;
import yunyu.jxforum.core.user.dto.UpdateProfileRequest;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.SwitchCampusVO;
import yunyu.jxforum.core.user.vo.UserLoginVO;
import yunyu.jxforum.core.user.vo.UserProfileVO;

/**
 * 用户模块（小程序端）。
 * <p>网关映射：{@code /wechatapi/user/**} → {@code /api/user/**}。
 * <p>本类只做「参数校验 + 调 service + 包 R」，无任何业务分支。
 */
@Tag(name = "01-用户", description = "微信登录 / 我的资料 / 切换校区")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "微信登录", description = "code2session 换 openid，无则注册，返回 JWT（默认 7 天）")
    @PostMapping("/login")
    public R<UserLoginVO> login(@Valid @RequestBody LoginRequest request) {
        return R.ok(userService.login(request));
    }

    @Operation(summary = "获取当前用户信息", description = "用户主表 + 教育资料合并；手机号脱敏")
    @GetMapping("/me")
    public R<UserProfileVO> me(@CurrentUserId Long userId) {
        return R.ok(userService.getMergedProfile(userId));
    }

    @Operation(summary = "查看用户公开资料", description = "查看任意用户的主表+教育资料；学号等非公开字段对非本人不下发")
    @GetMapping("/{userId}")
    public R<UserProfileVO> profile(@CurrentUserId(required = false) Long viewerId,
                                    @PathVariable Long userId) {
        UserProfileVO vo = userService.getMergedProfile(userId);
        // 非本人查看：隐藏学号等敏感教育信息（手机号已在 VO 内脱敏）
        if (viewerId == null || !viewerId.equals(userId)) {
            vo.setStudentId(null);
        }
        return R.ok(vo);
    }

    @Operation(summary = "更新资料", description = "只更新传入的非 null 字段")
    @PutMapping("/profile")
    public R<UserProfileVO> updateProfile(@CurrentUserId Long userId,
                                          @Valid @RequestBody UpdateProfileRequest request) {
        return R.ok(userService.updateProfile(userId, request));
    }

    @Operation(summary = "切换校区", description = "首次设置免费；后续切换首次免费，再次消耗积分（digital-service 扣费）")
    @Idempotent(biz = "user.switch-campus")
    @PostMapping("/switch-campus")
    public R<SwitchCampusVO> switchCampus(@CurrentUserId Long userId,
                                          @Valid @RequestBody SwitchCampusRequest request) {
        return R.ok(userService.switchCampus(userId, request));
    }
}
