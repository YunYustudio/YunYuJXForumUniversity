package yunyu.jxforum.digital.admin.vo;

import lombok.Data;
import yunyu.jxforum.digital.admin.entity.AdminUser;

/**
 * 管理员出参（绝不携带密码哈希）。
 */
@Data
public class AdminUserVO {

    private Long id;
    private String username;
    private String displayName;
    private Long roleId;
    private String roleKey;
    private String roleName;
    private String status;
    private Boolean mustChangePassword;
    private Long lastLoginAt;
    private Long createdAt;

    public static AdminUserVO of(AdminUser user) {
        return of(user, null);
    }

    public static AdminUserVO of(AdminUser user, AdminRoleVO role) {
        if (user == null) {
            return null;
        }
        AdminUserVO vo = new AdminUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setDisplayName(user.getDisplayName());
        vo.setRoleId(user.getRoleId());
        vo.setStatus(user.getStatus());
        vo.setMustChangePassword(user.getMustChangePassword());
        vo.setLastLoginAt(user.getLastLoginAt());
        vo.setCreatedAt(user.getCreatedAt());
        if (role != null) {
            vo.setRoleKey(role.getRoleKey());
            vo.setRoleName(role.getRoleName());
        }
        return vo;
    }
}
