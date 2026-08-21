package yunyu.jxforum.core.support.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import yunyu.jxforum.core.support.auth.AuthProperties;
import yunyu.jxforum.core.support.client.IdentityVerifyProperties;
import yunyu.jxforum.core.support.client.InternalProperties;
import yunyu.jxforum.core.support.client.WxPayProperties;
import yunyu.jxforum.core.support.client.WxProperties;

import java.util.Arrays;

/**
 * 生产环境安全启动校验器。
 * <p>当 {@code prod} profile 激活时，检查所有安全敏感配置项是否已正确覆盖：
 * <ul>
 *   <li>JWT_SECRET 不能是公开默认值</li>
 *   <li>INTERNAL_TOKEN 不能是公开默认值</li>
 *   <li>5 个 mock 开关必须全部为 false</li>
 *   <li>internal-token-bypass 必须为 false</li>
 * </ul>
 * 任一校验失败即抛异常，应用拒绝启动（fail-fast）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProdSecurityValidator {

    private static final String DEFAULT_JWT_SECRET = "jx-yunyu-forum-default-dev-secret-please-change-me";
    private static final String DEFAULT_INTERNAL_TOKEN = "dev-internal-token";
    private static final String DEFAULT_HMAC_KEY = "jx-yunyu-identity-hmac-default-key";

    private final Environment environment;
    private final AuthProperties authProperties;
    private final InternalProperties internalProperties;
    private final WxProperties wxProperties;
    private final WxPayProperties wxPayProperties;
    private final IdentityVerifyProperties identityVerifyProperties;

    @PostConstruct
    void validate() {
        boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (!isProd) {
            return;
        }
        log.info("[SECURITY] prod profile 激活，执行安全启动校验");
        StringBuilder errors = new StringBuilder();

        // 1. JWT_SECRET 不能是默认值
        String jwtSecret = environment.getProperty("yunyu.jwt.secret");
        if (jwtSecret == null || jwtSecret.equals(DEFAULT_JWT_SECRET) || jwtSecret.length() < 32) {
            errors.append("JWT_SECRET 未设置或为公开默认值或长度不足 32 字符；");
        }

        // 2. INTERNAL_TOKEN 不能是默认值
        String internalToken = internalProperties.getToken();
        if (internalToken == null || internalToken.equals(DEFAULT_INTERNAL_TOKEN)) {
            errors.append("INTERNAL_TOKEN 未设置或为公开默认值；");
        }

        // 3. 5 个 mock 开关必须全部 false
        if (wxProperties.isMockLogin()) {
            errors.append("WX_MOCK_LOGIN 仍为 true；");
        }
        if (wxPayProperties.isMockEnabled()) {
            errors.append("WX_PAY_MOCK 仍为 true；");
        }
        if (identityVerifyProperties.isMockEnabled()) {
            errors.append("IDENTITY_MOCK_ENABLED 仍为 true；");
        }
        String internalMock = environment.getProperty("yunyu.internal.mock");
        if ("true".equalsIgnoreCase(internalMock)) {
            errors.append("INTERNAL_MOCK 仍为 true；");
        }

        // 4. internal-token-bypass 必须为 false
        if (authProperties.isInternalTokenBypass()) {
            errors.append("internal-token-bypass 仍为 true（生产环境必须关闭）；");
        }

        // 5. HMAC key 不能是默认值
        if (DEFAULT_HMAC_KEY.equals(identityVerifyProperties.getHmacKey())) {
            errors.append("IDENTITY_HMAC_KEY 为公开默认值；");
        }

        if (errors.length() > 0) {
            log.error("[SECURITY] 生产环境安全校验失败：{}", errors);
            throw new IllegalStateException("生产环境安全校验失败: " + errors);
        }
        log.info("[SECURITY] 生产环境安全校验通过");
    }
}
