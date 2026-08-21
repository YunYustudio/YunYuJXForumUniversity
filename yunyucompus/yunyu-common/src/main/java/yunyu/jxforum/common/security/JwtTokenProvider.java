package yunyu.jxforum.common.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

/**
 * 无状态 JWT 签发与校验（jjwt 0.12.x API）。
 * <p>小程序端登录态 7 天；管理后台登录态由 digital-service 自行设置更短过期。
 */
@Component
public class JwtTokenProvider {

    private final JwtProperties properties;
    private final SecretKey secretKey;

    public JwtTokenProvider(JwtProperties properties) {
        this.properties = properties;
        this.secretKey = Keys.hmacShaKeyFor(properties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String issue(String subject, Map<String, Object> claims) {
        return issue(subject, claims, properties.getExpiration());
    }

    /**
     * 以自定义有效期签发 token：管理后台登录态需要比小程序端（7 天）短得多的过期时间。
     *
     * @param ttlMillis 有效期毫秒数，非正数时回退到全局默认值
     */
    public String issue(String subject, Map<String, Object> claims, long ttlMillis) {
        long now = System.currentTimeMillis();
        long ttl = ttlMillis > 0 ? ttlMillis : properties.getExpiration();
        return Jwts.builder()
                .issuer(properties.getIssuer())
                .subject(subject)
                .claims(claims == null ? Map.of() : claims)
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttl))
                .signWith(secretKey)
                .compact();
    }

    public Claims parse(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(secretKey)
                    .requireIssuer(properties.getIssuer())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            throw BizException.of(ResultCode.AUTH_TOKEN_EXPIRED);
        } catch (JwtException | IllegalArgumentException e) {
            throw BizException.of(ResultCode.AUTH_TOKEN_INVALID);
        }
    }

    public boolean isValid(String token) {
        try {
            parse(token);
            return true;
        } catch (BizException e) {
            return false;
        }
    }
}
