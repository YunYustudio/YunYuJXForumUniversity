package yunyu.jxforum.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置：密钥与过期时间一律环境变量注入（《ARCHITECTURE.md》附录 A）。
 */
@Component
@ConfigurationProperties(prefix = "yunyu.jwt")
public class JwtProperties {

    /** HMAC-SHA 密钥，长度需 >= 32 字节；生产由 JWT_SECRET 环境变量注入。 */
    private String secret = "jx-yunyu-forum-default-dev-secret-please-change-me";

    /** 过期毫秒数，默认 7 天。 */
    private long expiration = 7L * 24 * 60 * 60 * 1000;

    /** 签发者。 */
    private String issuer = "jx-yunyu-forum";

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getExpiration() {
        return expiration;
    }

    public void setExpiration(long expiration) {
        this.expiration = expiration;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }
}
