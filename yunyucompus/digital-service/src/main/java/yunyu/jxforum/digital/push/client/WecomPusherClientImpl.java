package yunyu.jxforum.digital.push.client;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import lombok.extern.slf4j.Slf4j;

/**
 * 桌面企微推送助手客户端。
 * <p>助手是一台常驻 PC 上的本地 HTTP 服务（模拟企微客户端发消息），因此：
 * <ul>
 *   <li>网络抖动/助手重启很常见，超时一律返回 {@code uncertain}，由上层按"已发送"记账，<b>宁可漏推也不能刷屏</b>；</li>
 *   <li>{@code yunyu.push.mock=true}（dev 默认）时只打日志，避免本地联调把真实群刷爆。</li>
 * </ul>
 */
@Slf4j
@Component
public class WecomPusherClientImpl implements WecomPusherClient {

    private static final String SEND_PATH = "/send";

    private final PushProperties properties;
    private final RestClient restClient;

    public WecomPusherClientImpl(PushProperties properties) {
        this.properties = properties;
        Duration timeout = Duration.ofMillis(properties.getTimeoutMillis());
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(properties.getPusherBaseUrl())
                .build();
    }

    @Override
    public WxSendResult send(String chatId, String content) {
        if (properties.isMock()) {
            log.warn("[WECOM][MOCK] 跳过真实群推送 chatId={} content={}", chatId, abbreviate(content));
            return WxSendResult.ok("{\"mock\":true}");
        }
        if (!StringUtils.hasText(chatId)) {
            return WxSendResult.fail(-1, "缺少群标识", null);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("chatId", chatId);
        body.put("content", content);
        try {
            Map<?, ?> resp = restClient.post()
                    .uri(SEND_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            if (resp == null) {
                return WxSendResult.uncertain("推送助手无响应");
            }
            Object ok = resp.get("success") != null ? resp.get("success") : resp.get("ok");
            boolean success = ok == null ? resp.get("errcode") == null : Boolean.parseBoolean(String.valueOf(ok));
            return success
                    ? WxSendResult.ok(resp.toString())
                    : WxSendResult.fail(-1, String.valueOf(resp.get("message")), resp.toString());
        } catch (Exception e) {
            log.warn("[WECOM] 群推送异常 chatId={} cause={}", chatId, e.getMessage());
            return WxSendResult.uncertain(e.getMessage());
        }
    }

    private String abbreviate(String text) {
        if (text == null) {
            return "";
        }
        return text.length() <= 60 ? text : text.substring(0, 60) + "…";
    }
}
