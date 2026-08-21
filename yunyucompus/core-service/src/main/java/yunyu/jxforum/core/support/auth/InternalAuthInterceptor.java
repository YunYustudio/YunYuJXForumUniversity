package yunyu.jxforum.core.support.auth;

import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.support.client.InternalProperties;

/**
 * 服务间内部接口守卫，注册在 {@code /api/internal/**}（digital → core 的反向调用）。
 * <p>该前缀在网关侧被 {@code InternalPathGuardFilter} 拦掉公网直达，这里再做一次
 * {@code X-Internal-Token} 强校验：**不接受 JWT，也不接受空 token**，纵深防御。
 */
@RequiredArgsConstructor
public class InternalAuthInterceptor implements HandlerInterceptor {

    private final InternalProperties internalProperties;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        String token = request.getHeader(CommonConstants.HEADER_INTERNAL_TOKEN);
        if (!StringUtils.hasText(token) || !token.equals(internalProperties.getToken())) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        return true;
    }
}
