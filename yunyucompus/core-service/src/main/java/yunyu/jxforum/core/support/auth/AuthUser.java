package yunyu.jxforum.core.support.auth;

import java.util.Set;

/**
 * 当前请求的登录主体（由 {@link AuthInterceptor} 解析 JWT 后放入 {@link UserContext}）。
 *
 * @param userId      用户主键（JWT subject）
 * @param role        角色，小程序端为 user/campus_admin；后台端由 digital-service 签发
 * @param status      账号状态 active/disabled/banned
 * @param admin       是否为管理后台身份（role 命中管理员集合）
 * @param permissions 权限点集合（仅管理员有值，super_admin 为 {"*"}）
 */
public record AuthUser(Long userId, String role, String status, boolean admin, Set<String> permissions) {

    /** 兼容旧构造（无权限点，用于小程序端用户）。 */
    public AuthUser(Long userId, String role, String status, boolean admin) {
        this(userId, role, status, admin, Set.of());
    }

    /** 判断是否拥有指定权限点（支持 "*" 通配符）。 */
    public boolean hasPermission(String perm) {
        if (permissions == null || permissions.isEmpty()) {
            return false;
        }
        return permissions.contains("*") || permissions.contains(perm);
    }
}
