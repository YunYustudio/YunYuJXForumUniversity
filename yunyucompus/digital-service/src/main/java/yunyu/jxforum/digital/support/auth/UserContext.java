package yunyu.jxforum.digital.support.auth;

/**
 * 当前登录用户线程上下文（digital-service）。
 * <p>仅在 Web 层使用；Service 层一律通过方法入参接收 {@code userId}。
 */
public final class UserContext {

    private static final ThreadLocal<Long> HOLDER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(Long userId) {
        HOLDER.set(userId);
    }

    public static Long get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }
}
