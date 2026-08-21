package yunyu.jxforum.core.support.auth;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 鉴权相关可调项。
 * <p>管理后台的登录态由 digital-service 的 admin_user 体系签发，core 只做「验签 + 角色白名单」校验，
 * 两侧必须共用同一个 {@code JWT_SECRET}（部署 .env 统一注入）。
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
     * <p>默认 false（安全优先）：生产环境需要时通过 {@code yunyu.auth.internal-token-bypass=true} 显式开启。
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
