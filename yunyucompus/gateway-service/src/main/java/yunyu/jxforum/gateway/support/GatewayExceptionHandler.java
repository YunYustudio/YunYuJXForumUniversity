package yunyu.jxforum.gateway.support;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

/**
 * 网关统一异常处理器（最高优先级，{@code @Order(-2)}）。
 *
 * <p>网关默认的错误响应（{@code DefaultErrorWebExceptionHandler}）是
 * {@code {timestamp,path,status,error,...}} 形状，与业务侧 {@code R{code,message,data}} 不一致，
 * 前端需写两套解析。本处理器把网关层抛出的任何异常统一成与 {@code R} 一致的 JSON 信封，
 * 让前端在网关 / 业务层拿到同一套错误结构。
 */
@Slf4j
@Component
@Order(-2)
@RequiredArgsConstructor
public class GatewayExceptionHandler implements WebExceptionHandler {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(ex);
        }
        int status = resolveStatus(ex);
        String code = resolveCode(status);
        String message = resolveMessage(status, ex);

        log.warn("[GATEWAY-ERR] status={} path={} type={} msg={}",
                status, exchange.getRequest().getPath(), ex.getClass().getSimpleName(), ex.getMessage());

        response.setStatusCode(HttpStatus.valueOf(status));
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", code);
        body.put("message", message);
        body.put("data", null);
        body.put("timestamp", System.currentTimeMillis());
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(body);
            return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
        } catch (Exception e) {
            return response.setComplete();
        }
    }

    private static int resolveStatus(Throwable ex) {
        if (ex instanceof ResponseStatusException rse) {
            return rse.getStatusCode().value();
        }
        return HttpStatus.INTERNAL_SERVER_ERROR.value();
    }

    private static String resolveCode(int status) {
        return switch (status) {
            case 400 -> "COMMON_PARAM_INVALID";
            case 401 -> "AUTH_TOKEN_INVALID";
            case 403 -> "AUTH_FORBIDDEN";
            case 404 -> "COMMON_NOT_FOUND";
            case 429 -> "COMMON_RATE_LIMITED";
            default -> "COMMON_SERVER_ERROR";
        };
    }

    private static String resolveMessage(int status, Throwable ex) {
        if (ex instanceof ResponseStatusException rse && rse.getReason() != null) {
            return rse.getReason();
        }
        return switch (status) {
            case 400 -> "请求参数不正确";
            case 401 -> "未登录或登录凭证无效";
            case 403 -> "无权访问";
            case 404 -> "资源不存在";
            case 429 -> "请求过于频繁，请稍后再试";
            default -> "网关处理异常，请稍后重试";
        };
    }
}
