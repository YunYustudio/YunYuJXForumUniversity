package yunyu.jxforum.core.support.client;

import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import cn.hutool.crypto.digest.DigestUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

/**
 * {@link WxAuthClient} 默认实现。
 * <p>{@code yunyu.wx.mock-login=true} 时不调微信，按 code 的 MD5 派生模拟 openid，
 * 仅用于本地/联调环境；真实体验版和生产环境必须关闭该开关并配置 {@code WX_APPID} / {@code WX_SECRET}。
 */
@Slf4j
@Component
public class WxAuthClientImpl implements WxAuthClient {

    private static final String MOCK_OPENID_PREFIX = "mock_";

    private final WxProperties properties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public WxAuthClientImpl(WxProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.restClient = RestClient.builder().build();
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    void warnIfMisconfigured() {
        if (properties.isMockLogin()) {
            log.warn("[WX] mock 登录已开启（yunyu.wx.mock-login=true），不会真实调用微信 jscode2session，仅限开发/联调环境");
        } else if (!StringUtils.hasText(properties.getAppid()) || !StringUtils.hasText(properties.getSecret())) {
            log.error("[WX] mock 登录已关闭但未配置 WX_APPID/WX_SECRET，登录接口将不可用");
        }
    }

    @Override
    public WxSession code2Session(String code) {
        if (!StringUtils.hasText(code)) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "登录凭证 code 不能为空");
        }
        if (properties.isMockLogin()) {
            String openId = MOCK_OPENID_PREFIX + DigestUtil.md5Hex(code).substring(0, 20);
            return new WxSession(openId, null, null);
        }
        if (!StringUtils.hasText(properties.getAppid()) || !StringUtils.hasText(properties.getSecret())) {
            log.error("[WX] 缺少 appid/secret，无法换取 openid");
            throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "微信登录未配置，请联系管理员");
        }

        Map<?, ?> body;
        try {
            // 微信偶尔会以 text/plain 返回 JSON；先读原文再解析，避免
            // RestClient 因 Content-Type 不规范而找不到 Map 转换器。
            String raw = restClient.get()
                    .uri(properties.getCode2sessionUrl()
                            + "?appid={appid}&secret={secret}&js_code={code}&grant_type=authorization_code",
                            properties.getAppid(), properties.getSecret(), code)
                    .retrieve()
                    .body(String.class);
            if (!StringUtils.hasText(raw)) {
                throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "微信服务无响应");
            }
            body = objectMapper.readValue(raw, Map.class);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("[WX] jscode2session 响应解析异常: {}", e.getMessage());
            throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "微信服务返回格式异常，请稍后重试");
        }

        if (body == null) {
            throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "微信服务无响应");
        }
        Object errcode = body.get("errcode");
        if (errcode != null && !"0".equals(String.valueOf(errcode))) {
            log.warn("[WX] jscode2session 返回错误 errcode={} errmsg={}", errcode, body.get("errmsg"));
            throw new BizException(ResultCode.AUTH_TOKEN_INVALID, "微信登录凭证已失效，请重试");
        }
        Object openId = body.get("openid");
        if (openId == null) {
            throw new BizException(ResultCode.AUTH_TOKEN_INVALID, "微信登录凭证无效");
        }
        Object unionId = body.get("unionid");
        Object sessionKey = body.get("session_key");
        return new WxSession(String.valueOf(openId),
                unionId == null ? null : String.valueOf(unionId),
                sessionKey == null ? null : String.valueOf(sessionKey));
    }
}
