package yunyu.jxforum.digital.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 管理员账号（管理后台登录主体，与小程序 user 表完全隔离）。
 * <p>密码只存 bcrypt 哈希，任何出参都不得携带 {@code passwordHash}。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_admin_user")
public class AdminUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 登录用户名，全局唯一。 */
    private String username;

    /** bcrypt 密码哈希。 */
    @TableField(select = false)
    private String passwordHash;

    /** 显示名。 */
    private String displayName;

    /** 角色 ID。 */
    private Long roleId;

    /** 状态：active / disabled。 */
    private String status;

    /** 是否需要首次登录强制改密（种子管理员默认 true）。 */
    private Boolean mustChangePassword;

    /** 最后登录时间(ms)。 */
    private Long lastLoginAt;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
