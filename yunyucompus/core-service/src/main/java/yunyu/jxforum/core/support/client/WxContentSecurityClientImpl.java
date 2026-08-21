package yunyu.jxforum.core.support.client;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;

import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.support.config.SysConfigReader;

/**
 * {@link WxContentSecurityClient} 默认实现。
 * <p>access_token 缓存到 Redis（微信侧有效期 7200s，这里按 7000s 缓存留余量），多实例共享避免刷爆配额。
 * <p>失败策略由 {@code yunyu.wx.content-security-strict} 控制；生产默认 fail-closed。
 */
@Slf4j
@Component
public class WxContentSecurityClientImpl implements WxContentSecurityClient {

    private static final long ACCESS_TOKEN_TTL_SECONDS = 7000L;
    /** msgSecCheck scene=2 表示评论（社交日志/评论场景），文本类 UGC 统一用 2。 */
    private static final int SCENE_COMMENT = 2;

    /** 内容安全：YAML 总开关开启后，再读取后台文本子开关。 */
    private static final String CACHE_KEY_TEXT_CHECK = "ugcTextCheckEnabled";
    /** 内容安全：YAML 总开关开启后，再读取后台图片子开关。 */
    private static final String CACHE_KEY_IMAGE_CHECK = "ugcImageCheckEnabled";

    private final WxProperties properties;
    private final StringRedisTemplate stringRedisTemplate;
    private final SysConfigReader sysConfigReader;
    private final RestClient restClient;

    public WxContentSecurityClientImpl(WxProperties properties, StringRedisTemplate stringRedisTemplate,
            SysConfigReader sysConfigReader) {
        this.properties = properties;
        this.stringRedisTemplate = stringRedisTemplate;
        this.sysConfigReader = sysConfigReader;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(4));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    @Override
    public Suggest checkText(String content, String openId) {
        if (!textCheckEnabled() || !StringUtils.hasText(content)) {
            return Suggest.PASS;
        }
        if (!StringUtils.hasText(properties.getAppid()) || !StringUtils.hasText(properties.getSecret())) {
            return unavailableText("未配置 appid/secret");
        }
        if (!StringUtils.hasText(openId)) {
            return unavailableText("发布者 openid 为空");
        }
        String accessToken = accessToken();
        if (!StringUtils.hasText(accessToken)) {
            return unavailableText("获取 access_token 失败");
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("content", content);
            payload.put("version", 2);
            payload.put("scene", SCENE_COMMENT);
            payload.put("openid", openId);
            Map<?, ?> body = restClient.post()
                    .uri(properties.getMsgSecCheckUrl() + "?access_token={token}", accessToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(Map.class);
            return parse(body);
        } catch (Exception e) {
            if (e instanceof BizException bizException) {
                throw bizException;
            }
            return unavailableText("文本检测请求异常 type=" + e.getClass().getSimpleName());
        }
    }

    @Override
    public void checkImage(byte[] imageData, String contentType, String openId) {
        if (!imageCheckEnabled()) {
            return;
        }
        if (imageData == null || imageData.length == 0) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "待检测图片不能为空");
        }
        if (!StringUtils.hasText(properties.getAppid()) || !StringUtils.hasText(properties.getSecret())) {
            unavailableImage("未配置 appid/secret");
            return;
        }
        if (!StringUtils.hasText(openId)) {
            unavailableImage("上传者 openid 为空");
            return;
        }
        String accessToken = accessToken();
        if (!StringUtils.hasText(accessToken)) {
            unavailableImage("获取 access_token 失败");
            return;
        }
        try {
            HttpHeaders partHeaders = new HttpHeaders();
            partHeaders.setContentType(MediaType.parseMediaType(contentType));
            ByteArrayResource resource = new ByteArrayResource(imageData) {
                @Override
                public String getFilename() {
                    return contentType.endsWith("gif") ? "security.gif" : "security.jpg";
                }
            };
            MultiValueMap<String, Object> multipart = new LinkedMultiValueMap<>();
            multipart.add("media", new HttpEntity<>(resource, partHeaders));
            Map<?, ?> body = restClient.post()
                    .uri(properties.getImgSecCheckUrl() + "?access_token={token}", accessToken)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(multipart)
                    .retrieve()
                    .body(Map.class);
            parseImage(body);
        } catch (Exception e) {
            if (e instanceof BizException bizException) {
                throw bizException;
            }
            unavailableImage("图片检测请求异常 type=" + e.getClass().getSimpleName());
        }
    }

    private Suggest parse(Map<?, ?> body) {
        if (body == null) {
            return Suggest.PASS;
        }
        Object errcode = body.get("errcode");
        if (errcode != null && !"0".equals(String.valueOf(errcode))) {
            // 40001 等 token 失效场景：清缓存下次重新获取
            if ("40001".equals(String.valueOf(errcode)) || "42001".equals(String.valueOf(errcode))) {
                safeDeleteToken();
            }
            return unavailableText("文本检测返回错误 errcode=" + errcode + " errmsg=" + body.get("errmsg"));
        }
        Object result = body.get("result");
        if (result instanceof Map<?, ?> resultMap) {
            String suggest = String.valueOf(resultMap.get("suggest"));
            if ("risky".equalsIgnoreCase(suggest)) {
                return Suggest.RISKY;
            }
            if ("review".equalsIgnoreCase(suggest)) {
                return Suggest.REVIEW;
            }
        }
        return Suggest.PASS;
    }

    void parseImage(Map<?, ?> body) {
        if (body == null) {
            unavailableImage("图片检测无响应");
            return;
        }
        String errcode = String.valueOf(body.get("errcode"));
        if ("0".equals(errcode)) {
            return;
        }
        if ("87014".equals(errcode)) {
            throw BizException.of(ResultCode.BIZ_IMAGE_BLOCKED);
        }
        // 微信旧版 imgSecCheck 对图片大小的判定可能与本地压缩结果存在偏差。
        // 40006 仅表示媒体大小超限，不代表内容违规，交由本地上传限制兜底。
        if ("40006".equals(errcode)) {
            log.warn("[WX-SEC] 图片检测媒体大小超限，降级放行 errmsg={}", body.get("errmsg"));
            return;
        }
        if ("40001".equals(errcode) || "42001".equals(errcode)) {
            safeDeleteToken();
        }
        unavailableImage("图片检测返回错误 errcode=" + errcode + " errmsg=" + body.get("errmsg"));
    }

    private Suggest unavailableText(String reason) {
        if (properties.isContentSecurityStrict()) {
            log.error("[WX-SEC] strict 文本检测失败 reason={}", reason);
            throw BizException.of(ResultCode.COMMON_SERVICE_UNAVAILABLE, "内容安全检测暂不可用，请稍后重试");
        }
        log.warn("[WX-SEC] 文本检测降级放行 reason={}", reason);
        return Suggest.PASS;
    }

    private void unavailableImage(String reason) {
        if (properties.isContentSecurityStrict()) {
            log.error("[WX-SEC] strict 图片检测失败 reason={}", reason);
            throw BizException.of(ResultCode.COMMON_SERVICE_UNAVAILABLE, "图片安全检测暂不可用，请稍后重试");
        }
        log.warn("[WX-SEC] 图片检测降级放行 reason={}", reason);
    }

    private String accessToken() {
        try {
            String cached = stringRedisTemplate.opsForValue().get(CoreConstants.CACHE_WX_ACCESS_TOKEN);
            if (StringUtils.hasText(cached)) {
                return cached;
            }
        } catch (Exception e) {
            log.debug("[WX-SEC] 读取 access_token 缓存失败 cause={}", e.getMessage());
        }
        try {
            Map<?, ?> body = restClient.get()
                    .uri(properties.getAccessTokenUrl()
                            + "?grant_type=client_credential&appid={appid}&secret={secret}",
                            properties.getAppid(), properties.getSecret())
                    .retrieve()
                    .body(Map.class);
            Object token = body == null ? null : body.get("access_token");
            if (token == null) {
                log.warn("[WX-SEC] 获取 access_token 失败 body={}", body);
                return null;
            }
            String value = String.valueOf(token);
            try {
                stringRedisTemplate.opsForValue().set(CoreConstants.CACHE_WX_ACCESS_TOKEN, value,
                        Duration.ofSeconds(ACCESS_TOKEN_TTL_SECONDS));
            } catch (Exception ignored) {
                // 缓存写失败不影响本次使用
            }
            return value;
        } catch (Exception e) {
            log.warn("[WX-SEC] 获取 access_token 异常 type={}", e.getClass().getSimpleName());
            return null;
        }
    }

    private void safeDeleteToken() {
        try {
            stringRedisTemplate.delete(CoreConstants.CACHE_WX_ACCESS_TOKEN);
        } catch (Exception ignored) {
            // 忽略
        }
    }

    /**
     * 文本检测开关：YAML 是部署级总开关，后台配置是运行时子开关。
     */
    private boolean textCheckEnabled() {
        return properties.isContentSecurityEnabled()
                && sysConfigReader.getBoolean(CACHE_KEY_TEXT_CHECK, true);
    }

    /**
     * 图片检测开关：YAML 是部署级总开关，后台配置是运行时子开关。
     */
    private boolean imageCheckEnabled() {
        return properties.isContentSecurityEnabled()
                && sysConfigReader.getBoolean(CACHE_KEY_IMAGE_CHECK, true);
    }
}
