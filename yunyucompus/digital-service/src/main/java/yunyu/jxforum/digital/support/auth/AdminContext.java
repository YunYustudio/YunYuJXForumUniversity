package yunyu.jxforum.digital.support.auth;

import java.util.Set;

/**
 * 管理员登录态线程上下文（digital-service）。
 * <p>只在 Web 层（拦截器 → 参数解析器 / 日志切面）使用；Service 层禁止直接调用，
 * 一律通过方法入参接收 {@code adminId}，保证 Service 可被定时任务 / 单测直接复用。
 */
public final class AdminContext {

    private static final ThreadLocal<Long> ID_HOLDER = new ThreadLocal<>();
    private static final ThreadLocal<String> NAME_HOLDER = new ThreadLocal<>();
    private static final ThreadLocal<String> ROLE_HOLDER = new ThreadLocal<>();
    private static final ThreadLocal<Set<String>> PERMS_HOLDER = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> MUST_CHANGE_HOLDER = new ThreadLocal<>();

    private AdminContext() {
    }

    public static void set(Long adminId) {
        ID_HOLDER.set(adminId);
    }

    public static void set(Long adminId, String username, String roleKey) {
        ID_HOLDER.set(adminId);
        NAME_HOLDER.set(username);
        ROLE_HOLDER.set(roleKey);
    }

    public static void set(Long adminId, String username, String roleKey, Set<String> permissions) {
        ID_HOLDER.set(adminId);
        NAME_HOLDER.set(username);
        ROLE_HOLDER.set(roleKey);
        PERMS_HOLDER.set(permissions);
    }

    public static Long get() {
        return ID_HOLDER.get();
    }

    /** JWT 携带的登录名，仅用于审计留痕。 */
    public static String getUsername() {
        return NAME_HOLDER.get();
    }

    /** JWT 携带的角色 key。 */
    public static String getRoleKey() {
        return ROLE_HOLDER.get();
    }

    /** JWT 携带的权限点集合（super_admin 为 {"*"}）。 */
    public static Set<String> getPermissions() {
        return PERMS_HOLDER.get();
    }

    /** JWT 携带的强制改密标记（种子管理员首启为 true）。 */
    public static Boolean getMustChangePassword() {
        return MUST_CHANGE_HOLDER.get();
    }

    public static void setMustChangePassword(Boolean mustChangePassword) {
        MUST_CHANGE_HOLDER.set(mustChangePassword);
    }

    /** 判断当前上下文是否拥有指定权限点（支持 "*" 通配符）。 */
    public static boolean hasPermission(String perm) {
        Set<String> perms = PERMS_HOLDER.get();
        if (perms == null || perms.isEmpty()) {
            return false;
        }
        return perms.contains("*") || perms.contains(perm);
    }

    public static void clear() {
        ID_HOLDER.remove();
        NAME_HOLDER.remove();
        ROLE_HOLDER.remove();
        PERMS_HOLDER.remove();
        MUST_CHANGE_HOLDER.remove();
    }
}
