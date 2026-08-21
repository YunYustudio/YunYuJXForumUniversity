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
import yunyu.jxforum.digital.push.dto.WecomPushRequest;
import yunyu.jxforum.digital.push.service.WecomPushService;

/**
 * 企微推送内部接口（core 发帖/审核通过后可即时触发，不必等 2 分钟轮询）。
 */
@Tag(name = "I04-内部-企微推送", description = "指定帖子群推送（服务间调用）")
@RestController
@RequestMapping("/api/internal/wecom")
@RequiredArgsConstructor
public class InternalWecomController {

    private final WecomPushService wecomPushService;

    @Operation(summary = "推送指定帖子", description = "按学校/校区匹配启用群，水位线 + 去重双重过滤；返回实际发出条数")
    @PostMapping("/push")
    public R<Integer> push(@Valid @RequestBody WecomPushRequest request) {
        return R.ok(wecomPushService.push(request));
    }
}
