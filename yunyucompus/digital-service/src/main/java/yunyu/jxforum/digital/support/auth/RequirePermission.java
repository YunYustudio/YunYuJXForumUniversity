package yunyu.jxforum.digital.support.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口级权限点校验（由 {@link AdminAuthInterceptor} 在 preHandle 阶段检查）。
 * <p>用法：在 Controller 方法或类上标注 {@code @RequirePermission("post:audit")}，
 * 用户拥有的权限集合（JWT {@code perms} 声明）中包含任意一个即放行（OR 逻辑）。
 * <p>{@code super_admin} 的权限为 {@code *}，自动匹配所有权限点。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequirePermission {

    /**
     * 权限点 key 数组（OR 逻辑：拥有其中任意一个即放行）。
     * 权限 key 与种子数据 {@code 02_seed_digital.sql} 中的 permissions 数组一致。
     */
    String[] value();
}
