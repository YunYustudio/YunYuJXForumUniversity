package yunyu.jxforum.core.support.auth;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.common.security.JwtTokenProvider;
import yunyu.jxforum.core.support.constant.CoreConstants;

/**
 * 登录态解析拦截器（游客友好）。
 * <p>规则：
 * <ol>
 *   <li>无 token：放行，{@link UserContext} 为空，仅 {@code @CurrentUserId(required=false)} 的接口能拿到 null；</li>
 *   <li>有 token 但非法/过期：直接抛 {@code AUTH_TOKEN_INVALID / AUTH_TOKEN_EXPIRED}，让前端明确去重新登录；</li>
 *   <li>有 token 且账号被禁用/封禁：抛 {@code AUTH_ACCOUNT_DISABLED}；</li>
 *   <li>类/方法标注 {@link RequireLogin} 而未登录：抛 {@code AUTH_TOKEN_MISSING}。</li>
 * </ol>
 * <p>网关当前不解析 JWT（见 gateway 静态路由配置），因此 core 自行验签，<b>不信任任何客户端传入的 X-User-Id</b>。
 * <p>管理员 JWT 携带 {@code perms} 声明（逗号分隔权限点），本拦截器解析后存入 {@link AuthUser}，
 * 供后续 {@link AdminAuthInterceptor} 做 {@link RequirePermission} 权限点校验。
 */
@Slf4j
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtTokenProvider jwtTokenProvider;
    private final AuthProperties authProperties;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        String token = resolveToken(request);
        if (StringUtils.hasText(token)) {
            Claims claims = jwtTokenProvider.parse(token);
            UserContext.set(toAuthUser(claims));
        }

        if (needLogin(handlerMethod) && UserContext.get() == null) {
            throw BizException.of(ResultCode.AUTH_TOKEN_MISSING);
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private AuthUser toAuthUser(Claims claims) {
        Long userId;
        try {
            userId = Long.valueOf(claims.getSubject());
        } catch (NumberFormatException e) {
            throw BizException.of(ResultCode.AUTH_TOKEN_INVALID);
        }
        String role = asString(claims.get("role"));
        String status = asString(claims.get("status"));
        if (status != null && !CoreConstants.USER_STATUS_ACTIVE.equals(status)) {
            throw BizException.of(ResultCode.AUTH_ACCOUNT_DISABLED);
        }
        boolean admin = role != null && authProperties.getAdminRoles().contains(role);
        Set<String> permissions = parsePermissions(claims.get("perms", String.class));
        return new AuthUser(userId, role, status, admin, permissions);
    }

    private Set<String> parsePermissions(String permsClaim) {
        if (!StringUtils.hasText(permsClaim)) {
            return Set.of();
        }
        return new HashSet<>(Arrays.asList(permsClaim.split(",")));
    }

    private boolean needLogin(HandlerMethod handlerMethod) {
        return handlerMethod.hasMethodAnnotation(RequireLogin.class)
                || handlerMethod.getBeanType().isAnnotationPresent(RequireLogin.class);
    }

    private static String resolveToken(HttpServletRequest request) {
        String header = request.getHeader(CommonConstants.HEADER_AUTHORIZATION);
        if (!StringUtils.hasText(header)) {
            return null;
        }
        if (header.startsWith(CommonConstants.BEARER_PREFIX)) {
            return header.substring(CommonConstants.BEARER_PREFIX.length()).trim();
        }
        // 兼容部分前端直接放裸 token
        return header.trim();
    }

    private static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
