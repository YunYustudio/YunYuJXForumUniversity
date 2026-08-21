package yunyu.jxforum.digital.support.auth;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 鉴权相关可调项（digital-service）。
 * <p>管理后台登录态由本服务 admin_user 体系签发，JWT 与 core 共用同一 {@code JWT_SECRET}。
 */
@Component
@ConfigurationProperties(prefix = "yunyu.auth")
public class AuthProperties {

    /** 是否开启 {@code /api/admin/**} 的角色校验，联调期可临时关闭（生产必须 true）。 */
    private boolean adminCheckEnabled = true;

    /** 管理后台角色白名单：JWT claim {@code role} 命中即视为管理员。 */
    private List<String> adminRoles = List.of("super_admin", "admin", "operator", "auditor", "campus_admin");

    /**
     * 是否允许携带正确的 X-Internal-Token 直接访问 admin 接口（服务间调用 / 运维脚本）。
     * <p>默认 false（安全优先）。
     */
    private boolean internalTokenBypass = false;

    public boolean isAdminCheckEnabled() {
        return adminCheckEnabled;
    }

    public void setAdminCheckEnabled(boolean adminCheckEnabled) {
        this.adminCheckEnabled = adminCheckEnabled;
    }

    public List<String> getAdminRoles() {
        return adminRoles;
    }

    public void setAdminRoles(List<String> adminRoles) {
        this.adminRoles = adminRoles;
    }

    public boolean isInternalTokenBypass() {
        return internalTokenBypass;
    }

    public void setInternalTokenBypass(boolean internalTokenBypass) {
        this.internalTokenBypass = internalTokenBypass;
    }
}
