package yunyu.jxforum.digital.controller;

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
 * <p>网关映射：{@code GET /adminapi/hello} → {@code GET /api/admin/hello}；
 * {@code GET /wechatapi/config} 等 digital 域路径同理转发到本服务。
 */
@Tag(name = "00-探活", description = "digital-service 启动与网关路由验证")
@RestController
@RequestMapping("/api")
public class HelloController {

    @Value("${spring.application.name}")
    private String applicationName;

    @Value("${server.port}")
    private String port;

    @Operation(summary = "Hello（digital-service 探活）")
    @GetMapping("/hello")
    public R<Map<String, Object>> hello() {
        return R.ok(buildPayload("用户端入口"));
    }

    @Operation(summary = "Hello（管理后台入口探活）")
    @GetMapping("/admin/hello")
    public R<Map<String, Object>> adminHello() {
        return R.ok(buildPayload("管理后台入口"));
    }

    private Map<String, Object> buildPayload(String entry) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("service", applicationName);
        data.put("port", port);
        data.put("database", "YunYu_compus_digital");
        data.put("entry", entry);
        data.put("message", "Hello from digital-service —— 积分 / 营销 / 消息 / 运营配置");
        data.put("serverTime", System.currentTimeMillis());
        return data;
    }
}
