package yunyu.jxforum.core.support.auth;

import java.time.Duration;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

/**
 * 文件上传频率限制拦截器（按用户 ID + 滑动窗口）。
 */
@RequiredArgsConstructor
public class UploadRateLimitInterceptor implements HandlerInterceptor {

    private static final String KEY_PREFIX = "upload:rate:";

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        UploadRateLimit limit = handlerMethod.getMethodAnnotation(UploadRateLimit.class);
        if (limit == null) {
            return true;
        }
        AuthUser user = UserContext.get();
        if (user == null || user.userId() == null) {
            throw BizException.of(ResultCode.AUTH_TOKEN_MISSING);
        }
        String key = KEY_PREFIX + user.userId();
        try {
            Long count = stringRedisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                stringRedisTemplate.expire(key, Duration.ofSeconds(limit.windowSeconds()));
            }
            if (count != null && count > limit.max()) {
                throw BizException.of(ResultCode.COMMON_RATE_LIMITED, "上传过于频繁，请稍后再试");
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            // Redis 不可用时降级放行，不阻断上传
        }
        return true;
    }
}
