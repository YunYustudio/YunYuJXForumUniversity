package yunyu.jxforum.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/**
 * 内部接口防护：{@code /api/internal/**} 只允许服务间调用，禁止经公网网关到达。
 * <p>网关重写规则会把 /wechatapi/xx → /api/xx，因此必须在入口就拦掉 internal 段。
 */
@Component
public class InternalPathGuardFilter implements GlobalFilter, Ordered {

    private static final String INTERNAL_SEGMENT = "/internal/";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        if (path.contains(INTERNAL_SEGMENT)) {
            ServerHttpResponse response = exchange.getResponse();
            response.setStatusCode(HttpStatus.NOT_FOUND);
            return response.setComplete();
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
