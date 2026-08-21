package yunyu.jxforum.digital.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新建管理员入参。
 */
@Data
public class AdminUserCreateRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(max = 64, message = "用户名过长")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 64, message = "密码长度 6-64 位")
    private String password;

    @Size(max = 64, message = "显示名过长")
    private String displayName;

    @NotNull(message = "角色不能为空")
    private Long roleId;

    /** 状态：active / disabled，缺省 active。 */
    private String status;
}
