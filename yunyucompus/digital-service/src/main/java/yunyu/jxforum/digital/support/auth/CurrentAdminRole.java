package yunyu.jxforum.digital.support.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 把当前登录管理员的角色 key（如 {@code super_admin}）注入到 {@code String} 参数。
 * <p>配合 {@link CurrentAdminRoleArgumentResolver} 使用，供 Service 层做角色层级 / 特权分离判断，
 * 避免 Service 直接依赖 {@link AdminContext}（保持定时任务 / 单测可独立复用）。
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentAdminRole {
}
