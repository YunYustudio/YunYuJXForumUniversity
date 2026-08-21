package yunyu.jxforum.digital.push.client;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import lombok.extern.slf4j.Slf4j;

/**
 * 微信订阅消息客户端。
 * <p>access_token 走 Redis 缓存（key {@code wx:access_token}），过期前 5 分钟刷新，
 * 避免与 core-service 各自刷新互相顶掉（微信同一 appid 只保留最后一次签发的 token）。
 * <p>{@code yunyu.push.mock=true}（dev 默认）时只打日志不真调。
 */
@Slf4j
@Component
public class WxSubscribeClientImpl implements WxSubscribeClient {

    private static final String TOKEN_KEY = "wx:access_token";
    private static final String TOKEN_URL =
            "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid={appid}&secret={secret}";
    private static final String SEND_URL =
            "https://api.weixin.qq.com/cgi-bin/message/subscribe/send?access_token={token}";

    private final PushProperties properties;
    private final StringRedisTemplate stringRedisTemplate;
    private final RestClient restClient;

    public WxSubscribeClientImpl(PushProperties properties, StringRedisTemplate stringRedisTemplate) {
        this.properties = properties;
        this.stringRedisTemplate = stringRedisTemplate;
        Duration timeout = Duration.ofMillis(properties.getTimeoutMillis());
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    @Override
    public WxSendResult send(String openid, String templateId, String page, Map<String, Object> data) {
        if (properties.isMock()) {
            log.warn("[SUBSCRIBE][MOCK] 跳过真实下发 openid={} template={} page={} data={}",
                    openid, templateId, page, data);
            return WxSendResult.ok("{\"mock\":true}");
        }
        if (!StringUtils.hasText(openid)) {
            return WxSendResult.fail(-1, "缺少 openid", null);
        }
        String accessToken = accessToken();
        if (!StringUtils.hasText(accessToken)) {
            return WxSendResult.uncertain("获取 access_token 失败");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("touser", openid);
        body.put("template_id", templateId);
        if (StringUtils.hasText(page)) {
            body.put("page", page);
        }
        body.put("data", wrapData(data));

        try {
            Map<?, ?> resp = restClient.post()
                    .uri(SEND_URL, accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            if (resp == null) {
                return WxSendResult.uncertain("微信无响应");
            }
            int errcode = resp.get("errcode") == null ? 0 : ((Number) resp.get("errcode")).intValue();
            String errmsg = String.valueOf(resp.get("errmsg"));
            return errcode == 0 ? WxSendResult.ok(resp.toString())
                    : WxSendResult.fail(errcode, errmsg, resp.toString());
        } catch (Exception e) {
            // 超时/网络异常：无法判断微信是否已投递，标记 uncertain 交由上层按"已发送"处理
            log.warn("[SUBSCRIBE] 下发异常 openid={} template={} err={}", openid, templateId, e.getMessage());
            return WxSendResult.uncertain(e.getMessage());
        }
    }

    /** 微信要求 {@code data} 为 {@code {"key": {"value": "..."}}} 结构。 */
    private Map<String, Object> wrapData(Map<String, Object> data) {
        Map<String, Object> wrapped = new LinkedHashMap<>();
        if (data != null) {
            data.forEach((k, v) -> wrapped.put(k, Map.of("value", v == null ? "" : v)));
        }
        return wrapped;
    }

    private String accessToken() {
        try {
            String cached = stringRedisTemplate.opsForValue().get(TOKEN_KEY);
            if (StringUtils.hasText(cached)) {
                return cached;
            }
        } catch (Exception e) {
            log.debug("读取 access_token 缓存失败: {}", e.getMessage());
        }
        try {
            Map<?, ?> resp = restClient.get()
                    .uri(TOKEN_URL, properties.getAppId(), properties.getAppSecret())
                    .retrieve()
                    .body(Map.class);
            if (resp == null || resp.get("access_token") == null) {
                log.error("[SUBSCRIBE] 获取 access_token 失败 resp={}", resp);
                return null;
            }
            String token = String.valueOf(resp.get("access_token"));
            long expiresIn = resp.get("expires_in") == null ? 7200L : ((Number) resp.get("expires_in")).longValue();
            try {
                stringRedisTemplate.opsForValue().set(TOKEN_KEY, token, Duration.ofSeconds(Math.max(60, expiresIn - 300)));
            } catch (Exception ignored) {
                // Redis 不可用时退化为每次现取，功能不受影响
            }
            return token;
        } catch (Exception e) {
            log.error("[SUBSCRIBE] 获取 access_token 异常: {}", e.getMessage());
            return null;
        }
    }
}
