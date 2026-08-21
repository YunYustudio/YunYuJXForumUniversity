package yunyu.jxforum.digital.support.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 把当前登录用户 ID 注入到 {@code Long} 参数。
 * <p>{@code required=false} 时游客可访问（拿到 null）；{@code required=true}（默认）未登录抛 {@code AUTH_TOKEN_MISSING}。
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUserId {

    boolean required() default true;
}
