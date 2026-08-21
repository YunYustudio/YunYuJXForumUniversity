package yunyu.jxforum.core.support.auth;

/**
 * 登录态线程上下文。
 * <p>只在 Web 层（拦截器 → 参数解析器）使用；<b>Service 层禁止直接调用</b>，
 * 一律通过方法入参接收 {@code userId}，保证 Service 可被定时任务 / 单测直接复用。
 */
public final class UserContext {

    private static final ThreadLocal<AuthUser> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(AuthUser user) {
        HOLDER.set(user);
    }

    public static AuthUser get() {
        return HOLDER.get();
    }

    public static Long userIdOrNull() {
        AuthUser user = HOLDER.get();
        return user == null ? null : user.userId();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
