package yunyu.jxforum.core.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import yunyu.jxforum.common.api.R;

/**
 * 探活 / 联调用示例接口。
 * <p>网关映射：{@code GET /wechatapi/hello} → {@code GET /api/hello}。
 */
@Tag(name = "00-探活", description = "core-service 启动与网关路由验证")
@RestController
@RequestMapping("/api")
public class HelloController {

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${server.port}")
    private String port;

    @Operation(summary = "Hello（core-service 探活）")
    @GetMapping("/hello")
    public R<Map<String, Object>> hello() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", applicationName);
        data.put("port", port);
        data.put("database", "YunYu_compus_core");
        data.put("message", "Hello from core-service —— 用户 / 帖子 / 跑腿主链路");
        data.put("serverTime", System.currentTimeMillis());
        return R.ok(data);
    }
}
