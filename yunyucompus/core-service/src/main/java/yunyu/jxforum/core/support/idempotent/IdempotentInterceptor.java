package yunyu.jxforum.core.support.idempotent;

import java.time.Duration;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.common.util.RedisKeys;
import yunyu.jxforum.core.support.auth.UserContext;

/**
 * {@link Idempotent} 的执行器：Redis {@code SET NX EX} 抢占幂等键。
 * <p>Key 会带上 userId 前缀，避免不同用户使用相同 Idempotency-Key 互相影响。
 * <p>Redis 不可用时<b>放行</b>（fail-open）：幂等是防抖，不该因缓存故障阻断主链路。
 */
@Slf4j
@RequiredArgsConstructor
public class IdempotentInterceptor implements HandlerInterceptor {

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        Idempotent annotation = handlerMethod.getMethodAnnotation(Idempotent.class);
        if (annotation == null) {
            return true;
        }
        String clientKey = request.getHeader(CommonConstants.HEADER_IDEMPOTENCY_KEY);
        if (!StringUtils.hasText(clientKey)) {
            return true;
        }

        Long userId = UserContext.userIdOrNull();
        String redisKey = RedisKeys.idem(annotation.biz(), (userId == null ? "anon" : userId) + ":" + clientKey);
        try {
            Boolean acquired = stringRedisTemplate.opsForValue()
                    .setIfAbsent(redisKey, "1", Duration.ofSeconds(annotation.ttlSeconds()));
            if (Boolean.FALSE.equals(acquired)) {
                throw BizException.of(ResultCode.COMMON_IDEMPOTENT_REPEAT);
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.warn("[IDEMPOTENT] Redis 不可用，放行 key={} cause={}", redisKey, e.getMessage());
        }
        return true;
    }
}
