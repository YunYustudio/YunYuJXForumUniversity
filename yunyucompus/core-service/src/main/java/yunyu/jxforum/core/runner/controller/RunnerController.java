package yunyu.jxforum.core.runner.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.runner.dto.RealnameCertifyRequest;
import yunyu.jxforum.core.runner.dto.RunnerCertifyRequest;
import yunyu.jxforum.core.runner.service.RunnerService;
import yunyu.jxforum.core.runner.vo.RunnerProfileVO;
import yunyu.jxforum.core.support.auth.CurrentUserId;

/**
 * 跑腿员（C 端）。网关映射：{@code /wechatapi/runner/**} → {@code /api/runner/**}。
 * <p>校园认证 + 实名认证（第三方核验 + HMAC 绑定）。
 */
@Tag(name = "F01-跑腿员", description = "校园认证 / 实名认证 / 档案查看")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RunnerController {

    private final RunnerService runnerService;

    @Operation(summary = "提交校园认证")
    @PostMapping("/runner/certify")
    public R<RunnerProfileVO> certify(@CurrentUserId Long userId,
                                      @Valid @RequestBody RunnerCertifyRequest request) {
        return R.ok(runnerService.certify(userId, request));
    }

    @Operation(summary = "提交实名认证", description = "身份证二要素核验 + HMAC 绑定防一证多号")
    @PostMapping("/runner/realname")
    public R<RunnerProfileVO> realname(@CurrentUserId Long userId,
                                       @Valid @RequestBody RealnameCertifyRequest request) {
        return R.ok(runnerService.realnameCertify(userId, request));
    }

    @Operation(summary = "我的跑腿员档案")
    @GetMapping("/runner/profile")
    public R<RunnerProfileVO> profile(@CurrentUserId Long userId) {
        return R.ok(runnerService.getProfile(userId));
    }
}
