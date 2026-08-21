package yunyu.jxforum.core.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台变更用户角色入参（授权某用户成为论坛管理员 / 撤销）。
 */
@Data
@Schema(description = "后台变更用户角色入参")
public class UpdateUserRoleRequest {

    @Schema(description = "目标角色：user 普通用户 / campus_admin 论坛管理员",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "^(user|campus_admin)$", message = "角色取值非法")
    private String role;

    @Schema(description = "变更说明，写入操作日志")
    @Size(max = 256, message = "变更说明最多 256 字")
    private String reason;
}
