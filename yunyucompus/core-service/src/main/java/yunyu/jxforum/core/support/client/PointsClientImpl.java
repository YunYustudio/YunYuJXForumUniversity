package yunyu.jxforum.core.support.client;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

/**
 * {@link PointsClient} 的 HTTP 实现，调用 digital-service 的内部接口。
 * <p>目标：{@code POST {digital-base-url}/api/internal/points/deduct}，携带 {@code X-Internal-Token}。
 * 该路径带 {@code /internal/} 段，网关侧被 {@code InternalPathGuardFilter} 拦截，只能服务间直连访问。
 * <p>{@code yunyu.internal.mock=true}（dev 默认）时只打日志不真调，避免 digital 未启动阻塞 core 联调。
 */
@Slf4j
@Component
public class PointsClientImpl implements PointsClient {

    private static final String DEDUCT_PATH = "/api/internal/points/deduct";

    private final InternalProperties properties;
    private final RestClient restClient;

    public PointsClientImpl(InternalProperties properties) {
        this.properties = properties;
        // 严格超时（默认 3000ms）：即使 digital-service 卡死也不会无限占用调用方(DB)的连接/线程。
        // 注：远程调用仍应尽量置于 @Transactional 之外，避免长事务持有 DB 连接；此处超时是第一道硬约束。
        Duration timeout = Duration.ofMillis(properties.getTimeoutMillis());
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(timeout);
        requestFactory.setReadTimeout(timeout);
        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl(properties.getDigitalBaseUrl())
                .defaultHeader(CommonConstants.HEADER_INTERNAL_TOKEN, properties.getToken())
                .build();
    }

    @Override
    public void deduct(Long userId, int points, String bizType, String bizId) {
        if (properties.isMock()) {
            log.warn("[POINTS][MOCK] 跳过真实扣分 userId={} points={} bizType={} bizId={}", userId, points, bizType, bizId);
            return;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("userId", userId);
        body.put("points", points);
        body.put("bizType", bizType);
        body.put("bizId", bizId);

        Map<?, ?> resp;
        try {
            resp = restClient.post()
                    .uri(DEDUCT_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
        } catch (Exception e) {
            log.error("[POINTS] 调用 digital 扣分失败 userId={} points={} cause={}", userId, points, e.getMessage());
            throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "积分服务暂不可用，请稍后重试");
        }

        if (resp == null) {
            throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "积分服务无响应");
        }
        String code = String.valueOf(resp.get("code"));
        if (!ResultCode.SUCCESS.getCode().equals(code)) {
            String message = resp.get("message") == null ? "积分扣减失败" : String.valueOf(resp.get("message"));
            log.warn("[POINTS] digital 返回失败 code={} message={}", code, message);
            throw new BizException(code, message);
        }
    }
}
