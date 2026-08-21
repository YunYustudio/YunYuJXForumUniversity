package yunyu.jxforum.core.support.auth;

import java.util.Set;

import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

/**
 * 论坛管理员角色守卫，注册在 {@code /api/forum-admin/**}（网关 {@code /wechatapi/forum-admin/**} 重写而来）。
 * <p>只校验当前登录用户的 {@code role} 是否在 {@link RequireRole} 允许集合内，
 * 不查后台网页体系的 {@code perms}（小程序 campus_admin 的 JWT 不携带 perms）。
 */
@Slf4j
public class ForumAdminRoleInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RequireRole methodAnno = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (methodAnno == null) {
            methodAnno = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (methodAnno == null) {
            return true;
        }
        AuthUser user = UserContext.get();
        if (user == null) {
            throw BizException.of(ResultCode.AUTH_TOKEN_MISSING);
        }
        Set<String> allowed = Set.of(methodAnno.value());
        if (!allowed.contains(user.role())) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        return true;
    }
}
