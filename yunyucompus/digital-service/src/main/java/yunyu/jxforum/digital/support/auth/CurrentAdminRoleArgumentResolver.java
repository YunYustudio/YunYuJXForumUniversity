package yunyu.jxforum.digital.support.auth;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

/**
 * 把 {@link CurrentAdminRole} 标注的 {@code String} 参数解析为当前登录管理员的角色 key（来自 {@link AdminContext}）。
 * <p>仅用于 Service 层做角色层级 / 特权分离判断——Service 不直接依赖 {@link AdminContext}，
 * 一律通过方法入参接收，保证定时任务 / 单测可直接复用。
 */
public class CurrentAdminRoleArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentAdminRole.class)
                && String.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                 NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        String roleKey = AdminContext.getRoleKey();
        if (roleKey == null) {
            throw BizException.of(ResultCode.AUTH_TOKEN_MISSING);
        }
        return roleKey;
    }
}
