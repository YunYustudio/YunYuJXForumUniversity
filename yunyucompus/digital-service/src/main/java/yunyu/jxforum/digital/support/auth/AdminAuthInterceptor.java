package yunyu.jxforum.digital.support.auth;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import io.jsonwebtoken.Claims;

import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.common.security.JwtTokenProvider;
import yunyu.jxforum.digital.support.client.InternalProperties;

/**
 * 管理后台接口守卫（digital-service），注册在 {@code /api/admin/**}（{@code /api/admin/login} 除外）与 {@code /api/internal/**}。
 * <p>规则：开启校验时，满足其一即放行——
 * <ol>
 *   <li>携带正确的 {@code X-Internal-Token}（服务间调用 / 运维脚本，{@link AuthProperties#isInternalTokenBypass()} 默认关）；</li>
 *   <li>JWT 解析成功且 claim {@code role} 命中 {@link AuthProperties#getAdminRoles()}（管理后台登录态由本服务签发）。</li>
 * </ol>
 * 放行后，若方法/类标注了 {@link RequirePermission}，还需校验 JWT {@code perms} 声明是否包含所需权限点（OR 逻辑，{@code *} 通配）。
 * 普通用户 token（无 role 或 role 不在白名单）访问 admin 接口将收到 {@code AUTH_FORBIDDEN}。
 */
@RequiredArgsConstructor
public class AdminAuthInterceptor implements HandlerInterceptor {

    private final AuthProperties authProperties;
    private final InternalProperties internalProperties;
    private final JwtTokenProvider jwtTokenProvider;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        if (!authProperties.isAdminCheckEnabled()) {
            return true;
        }
        if (authProperties.isInternalTokenBypass() && internalTokenMatched(request)) {
            // 内部调用放行时也构建上下文，保证审计/日志 operator_id 不为空
            AdminContext.set(0L, "internal", "internal", Set.of("*"));
            return true;
        }
        String token = resolveToken(request);
        if (!StringUtils.hasText(token)) {
            throw BizException.of(ResultCode.AUTH_TOKEN_MISSING);
        }
        Claims claims = jwtTokenProvider.parse(token);
        Long adminId = parseSubject(claims);
        String role = claims.get("role", String.class);
        if (role == null || !authProperties.getAdminRoles().contains(role)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        Set<String> permissions = parsePermissions(claims.get("perms", String.class));
        AdminContext.set(adminId, claims.get("username", String.class), role, permissions);

        // 强制改密拦截：token 标记需改密且非改密接口，则拒绝其余后台操作
        Boolean mustChange = claims.get("mustChangePassword", Boolean.class);
        AdminContext.setMustChangePassword(mustChange);
        if (Boolean.TRUE.equals(mustChange) && !isPasswordChangeRequest(request)) {
            throw BizException.of(ResultCode.AUTH_MUST_CHANGE_PASSWORD);
        }

        // 权限点校验
        checkPermission(handlerMethod);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AdminContext.clear();
    }

    private boolean isPasswordChangeRequest(HttpServletRequest request) {
        return "PUT".equalsIgnoreCase(request.getMethod())
                && "/api/admin/password".equals(request.getRequestURI());
    }

    private void checkPermission(HandlerMethod handlerMethod) {
        RequirePermission methodAnno = handlerMethod.getMethodAnnotation(RequirePermission.class);
        if (methodAnno == null) {
            methodAnno = handlerMethod.getBeanType().getAnnotation(RequirePermission.class);
        }
        if (methodAnno == null) {
            return;
        }
        Set<String> userPerms = AdminContext.getPermissions();
        if (userPerms == null || userPerms.isEmpty()) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        if (userPerms.contains("*")) {
            return;
        }
        for (String required : methodAnno.value()) {
            if (userPerms.contains(required)) {
                return;
            }
        }
        throw BizException.of(ResultCode.AUTH_FORBIDDEN);
    }

    private Set<String> parsePermissions(String permsClaim) {
        if (!StringUtils.hasText(permsClaim)) {
            return Set.of();
        }
        return new HashSet<>(Arrays.asList(permsClaim.split(",")));
    }

    private boolean internalTokenMatched(HttpServletRequest request) {
        String token = request.getHeader(CommonConstants.HEADER_INTERNAL_TOKEN);
        return StringUtils.hasText(token) && token.equals(internalProperties.getToken());
    }

    private Long parseSubject(Claims claims) {
        try {
            return Long.valueOf(claims.getSubject());
        } catch (NumberFormatException e) {
            throw BizException.of(ResultCode.AUTH_TOKEN_INVALID);
        }
    }

    private static String resolveToken(HttpServletRequest request) {
        String header = request.getHeader(CommonConstants.HEADER_AUTHORIZATION);
        if (!StringUtils.hasText(header)) {
            return null;
        }
        if (header.startsWith(CommonConstants.BEARER_PREFIX)) {
            return header.substring(CommonConstants.BEARER_PREFIX.length()).trim();
        }
        return header.trim();
    }
}
