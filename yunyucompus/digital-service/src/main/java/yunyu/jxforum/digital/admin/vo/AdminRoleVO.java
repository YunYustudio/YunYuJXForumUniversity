package yunyu.jxforum.digital.admin.vo;

import java.util.List;

import lombok.Data;
import yunyu.jxforum.digital.admin.entity.AdminRole;
import yunyu.jxforum.digital.admin.support.PermissionCodec;

/**
 * 角色出参。
 */
@Data
public class AdminRoleVO {

    private Long id;
    private String roleKey;
    private String roleName;
    private String description;
    private List<String> permissions;
    private Boolean isSystem;
    private String status;
    private Long createdAt;
    private Long updatedAt;

    public static AdminRoleVO of(AdminRole role) {
        if (role == null) {
            return null;
        }
        AdminRoleVO vo = new AdminRoleVO();
        vo.setId(role.getId());
        vo.setRoleKey(role.getRoleKey());
        vo.setRoleName(role.getRoleName());
        vo.setDescription(role.getDescription());
        vo.setPermissions(PermissionCodec.decode(role.getPermissions()));
        vo.setIsSystem(Boolean.TRUE.equals(role.getIsSystem()));
        vo.setStatus(role.getStatus());
        vo.setCreatedAt(role.getCreatedAt());
        vo.setUpdatedAt(role.getUpdatedAt());
        return vo;
    }
}
