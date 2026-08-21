package yunyu.jxforum.gateway.config;

import java.util.Arrays;

import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 网关生产环境安全启动校验器。
 * <p>当 {@code prod} profile 激活时，检查网关层安全敏感配置：
 * <ul>
 *   <li>CORS_ALLOWED_ORIGINS 不能为 {@code *}（生产环境必须限定具体域名）</li>
 *   <li>JWT_SECRET 不能是公开默认值</li>
 * </ul>
 * 任一校验失败即抛异常，应用拒绝启动（fail-fast）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GatewayProdSecurityValidator {

    private static final String DEFAULT_JWT_SECRET = "jx-yunyu-forum-default-dev-secret-please-change-me";

    private final Environment environment;

    @PostConstruct
    void validate() {
        boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");
        if (!isProd) {
            return;
        }
        log.info("[SECURITY] gateway prod profile 激活，执行安全启动校验");
        StringBuilder errors = new StringBuilder();

        // 1. CORS_ALLOWED_ORIGINS 不能为 *
        String corsOrigins = environment.getProperty("CORS_ALLOWED_ORIGINS");
        if (corsOrigins == null || corsOrigins.isBlank() || "*".equals(corsOrigins.trim())) {
            errors.append("CORS_ALLOWED_ORIGINS 未设置或为 *（生产环境必须限定具体域名，逗号分隔）；");
        }

        // 2. JWT_SECRET 不能是默认值
        String jwtSecret = environment.getProperty("yunyu.jwt.secret");
        if (jwtSecret == null || jwtSecret.equals(DEFAULT_JWT_SECRET) || jwtSecret.length() < 32) {
            errors.append("JWT_SECRET 未设置或为公开默认值或长度不足 32 字符；");
        }

        if (errors.length() > 0) {
            log.error("[SECURITY] 网关生产环境安全校验失败：{}", errors);
            throw new IllegalStateException("网关生产环境安全校验失败: " + errors);
        }
        log.info("[SECURITY] 网关生产环境安全校验通过");
    }
}
