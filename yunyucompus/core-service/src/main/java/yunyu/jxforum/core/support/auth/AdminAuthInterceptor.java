package yunyu.jxforum.core.support.auth;

import java.util.Set;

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
 * 管理后台接口守卫，注册在 /api/admin/**（网关 /adminapi/** 重写而来）。
 * 管理员账号体系在 digital-service，core 只校验：token 有效（由 AuthInterceptor 完成）+ 角色在白名单内。
 * 另放行携带正确 X-Internal-Token 的服务间调用（digital 回调 core、运维脚本）。
 * <p>放行后，若方法/类标注了 {@link RequirePermission}，还需校验 AuthUser 携带的权限点集合
 * 是否包含所需权限点（OR 逻辑，{@code *} 通配）。
 */
@RequiredArgsConstructor
public class AdminAuthInterceptor implements HandlerInterceptor {

    private final AuthProperties authProperties;
    private final InternalProperties internalProperties;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        if (!authProperties.isAdminCheckEnabled()) {
            return true;
        }
        if (authProperties.isInternalTokenBypass() && internalTokenMatched(request)) {
            return true;
        }
        AuthUser user = UserContext.get();
        if (user == null) {
            throw BizException.of(ResultCode.AUTH_TOKEN_MISSING);
        }
        if (!user.admin()) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }

        // 权限点校验
        checkPermission(handlerMethod, user);
        return true;
    }

    private void checkPermission(HandlerMethod handlerMethod, AuthUser user) {
        RequirePermission methodAnno = handlerMethod.getMethodAnnotation(RequirePermission.class);
        if (methodAnno == null) {
            methodAnno = handlerMethod.getBeanType().getAnnotation(RequirePermission.class);
        }
        if (methodAnno == null) {
            return;
        }
        Set<String> userPerms = user.permissions();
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

    private boolean internalTokenMatched(HttpServletRequest request) {
        String token = request.getHeader(CommonConstants.HEADER_INTERNAL_TOKEN);
        return StringUtils.hasText(token) && token.equals(internalProperties.getToken());
    }
}
