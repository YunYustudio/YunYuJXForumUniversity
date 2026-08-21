package yunyu.jxforum.digital.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 后台角色（RBAC 的权限载体）。
 * <p>{@code permissions} 为菜单 key 数组的 JSON 文本；{@code isSystem=1} 的内置角色不可删除、不可改 roleKey。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_admin_role")
public class AdminRole {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 角色标识，写入 JWT 的 role 声明，唯一。 */
    private String roleKey;

    /** 角色名称。 */
    private String roleName;

    /** 描述。 */
    private String description;

    /** 权限菜单 key 数组（JSON 文本，如 ["post:list","user:ban"]）。 */
    private String permissions;

    /** 是否内置角色（1 不可删）。 */
    private Boolean isSystem;

    /** 状态：active / disabled。 */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
