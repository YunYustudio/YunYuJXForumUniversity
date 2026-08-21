package yunyu.jxforum.digital.support.auth;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

/**
 * 把 {@link CurrentAdminId} 标注的 {@code Long} 参数解析为当前登录管理员 ID（来自 {@link AdminContext}）。
 */
public class CurrentAdminIdArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentAdminId.class)
                && Long.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        CurrentAdminId annotation = parameter.getParameterAnnotation(CurrentAdminId.class);
        Long adminId = AdminContext.get();
        if (adminId == null && (annotation == null || annotation.required())) {
            throw BizException.of(ResultCode.AUTH_TOKEN_MISSING);
        }
        return adminId;
    }
}
