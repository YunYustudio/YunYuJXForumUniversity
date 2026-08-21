package yunyu.jxforum.core.support.auth;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记接口必须登录（游客模式的反面）。
 * <p>可标在类上（整类需登录）或方法上。未携带有效 token 时抛 {@code AUTH_TOKEN_MISSING}。
 * <p>使用 {@link CurrentUserId}（required=true）的接口天然已强制登录，本注解用于无需 userId 入参但仍需登录的场景。
 */
@Documented
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireLogin {
}
