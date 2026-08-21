package yunyu.jxforum.digital.push.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.push.dto.SubscribeSendRequest;
import yunyu.jxforum.digital.push.service.SubscribeService;

/**
 * 订阅消息内部接口（core → digital）。
 * <p>路径 {@code /api/internal/**} 由网关拦截公网直达，digital 侧 {@code AdminAuthInterceptor} 校验 {@code X-Internal-Token}。
 * <p>返回 {@code false} 表示未发出（无额度/无模板/微信拒绝），调用方<b>不应</b>因此回滚业务事务。
 */
@Tag(name = "I03-内部-订阅消息", description = "订阅消息下发（服务间调用）")
@RestController
@RequestMapping("/api/internal/subscribe")
@RequiredArgsConstructor
public class InternalSubscribeController {

    private final SubscribeService subscribeService;

    @Operation(summary = "下发订阅消息", description = "消费一次授权额度，返回是否明确成功")
    @PostMapping("/send")
    public R<Boolean> send(@Valid @RequestBody SubscribeSendRequest request) {
        return R.ok(subscribeService.send(request));
    }
}
