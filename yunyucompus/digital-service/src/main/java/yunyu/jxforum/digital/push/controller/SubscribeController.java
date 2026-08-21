package yunyu.jxforum.digital.push.controller;

import java.util.List;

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
import yunyu.jxforum.digital.push.dto.SubscribeLogRequest;
import yunyu.jxforum.digital.push.service.SubscribeService;
import yunyu.jxforum.digital.push.vo.SubscribeTemplateVO;
import yunyu.jxforum.digital.support.auth.CurrentUserId;

/**
 * 订阅消息（用户端，小程序）。网关：{@code /wechatapi/subscribe/**} → {@code /api/subscribe/**}。
 * <p>小程序调 {@code wx.requestSubscribeMessage} 拿到用户选择后，必须回调 {@code /log} 上报，
 * 服务端才知道自己有一次发送额度。
 */
@Tag(name = "P08-订阅消息", description = "可订阅模板 / 上报订阅授权")
@RestController
@RequestMapping("/api/subscribe")
@RequiredArgsConstructor
public class SubscribeController {

    private final SubscribeService subscribeService;

    @Operation(summary = "可订阅模板", description = "返回启用中的模板，小程序据此发起授权")
    @GetMapping("/templates")
    public R<List<SubscribeTemplateVO>> templates() {
        return R.ok(subscribeService.enabledTemplates());
    }

    @Operation(summary = "上报订阅授权", description = "accepted=false 记 rejected，不占发送额度")
    @PostMapping("/log")
    public R<Void> log(@CurrentUserId Long userId, @Valid @RequestBody SubscribeLogRequest request) {
        subscribeService.logAuthorization(userId, request);
        return R.ok();
    }
}
