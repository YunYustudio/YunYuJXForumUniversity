package yunyu.jxforum.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import reactor.core.publisher.Mono;

/**
 * 网关层限流 Key 解析器。
 * <p>限流过滤器（RequestRateLimiter）默认不开启，仅在 {@code prod} profile 的路由中启用，
 * 以便本地/演示环境无 Redis 也能启动（见 application-prod.yml）。
 */
@Configuration
public class RateLimitConfig {

    /** 按客户端 IP 限流。作为默认 KeyResolver，供 RequestRateLimiter 工厂按类型自动装配。 */
    @Primary
    @Bean
    public KeyResolver ipKeyResolver() {
        return exchange -> {
            // 优先取 X-Forwarded-For（nginx 反代场景）
            String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return Mono.just(forwarded.split(",")[0].trim());
            }
            // 其次取 X-Real-IP（nginx 直连场景）
            String realIp = exchange.getRequest().getHeaders().getFirst("X-Real-IP");
            if (realIp != null && !realIp.isBlank()) {
                return Mono.just(realIp.trim());
            }
            // 兜底：TCP 远端地址
            return Mono.justOrEmpty(exchange.getRequest().getRemoteAddress())
                    .map(addr -> addr.getAddress().getHostAddress())
                    .defaultIfEmpty("unknown");
        };
    }

    /** 已登录用户按用户维度限流，未登录退化为 IP。 */
    @Bean
    public KeyResolver userKeyResolver() {
        return exchange -> {
            String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
            if (userId != null && !userId.isBlank()) {
                return Mono.just("u:" + userId);
            }
            // 未登录：退化到 IP 维度，同样优先 X-Forwarded-For / X-Real-IP
            String forwarded = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return Mono.just("ip:" + forwarded.split(",")[0].trim());
            }
            String realIp = exchange.getRequest().getHeaders().getFirst("X-Real-IP");
            if (realIp != null && !realIp.isBlank()) {
                return Mono.just("ip:" + realIp.trim());
            }
            return Mono.justOrEmpty(exchange.getRequest().getRemoteAddress())
                    .map(addr -> "ip:" + addr.getAddress().getHostAddress())
                    .defaultIfEmpty("ip:unknown");
        };
    }
}
