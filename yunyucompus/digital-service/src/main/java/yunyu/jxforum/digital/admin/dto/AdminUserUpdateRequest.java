package yunyu.jxforum.digital.admin.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 编辑管理员入参：字段为 null 表示不改。
 * <p>{@code password} 非空时重置密码（重新 bcrypt）。
 */
@Data
public class AdminUserUpdateRequest {

    @Size(max = 64, message = "显示名过长")
    private String displayName;

    private Long roleId;

    /** 状态：active / disabled。 */
    private String status;

    @Size(min = 6, max = 64, message = "密码长度 6-64 位")
    private String password;
}
