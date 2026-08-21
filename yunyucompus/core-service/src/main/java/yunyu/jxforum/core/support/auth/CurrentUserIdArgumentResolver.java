package yunyu.jxforum.core.support.auth;

import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

/**
 * 把 {@link CurrentUserId} 标注的 {@code Long} 参数解析为当前登录用户 ID。
 * <p>Controller 因此永远不用碰 header，Service 也永远从入参拿 userId。
 */
public class CurrentUserIdArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(CurrentUserId.class)
                && Long.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
        CurrentUserId annotation = parameter.getParameterAnnotation(CurrentUserId.class);
        Long userId = UserContext.userIdOrNull();
        if (userId == null && (annotation == null || annotation.required())) {
            throw BizException.of(ResultCode.AUTH_TOKEN_MISSING);
        }
        return userId;
    }
}
