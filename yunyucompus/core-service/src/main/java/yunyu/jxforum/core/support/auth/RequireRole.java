package yunyu.jxforum.core.support.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 按角色拦截（区别于 {@link RequirePermission} 的权限点模型）。
 * <p>用于「论坛管理员（campus_admin）从前台操作」这类场景：只认 {@code User.role}，
 * 不依赖后台网页体系的 {@code perms} 声明，避免两套权限体系混在一起。
 * <p>用法：标在 Controller 类或方法上，例如 {@code @RequireRole("campus_admin")}，
 * 当前登录用户 {@code role} 命中允许集合之一即放行。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    /** 允许的角色值集合（OR 逻辑）。 */
    String[] value();
}
