package yunyu.jxforum.core.support.auth;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 注入当前登录用户 ID（{@code Long}）。
 * <p>{@code required = false} 时用于「游客可读」接口：未登录注入 {@code null}，登录则注入真实 ID
 * （信息流按登录态过滤拉黑关系、回填点赞状态）。
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUserId {

    /** 是否必须登录，默认 true（未登录抛 {@code AUTH_TOKEN_MISSING}）。 */
    boolean required() default true;
}
