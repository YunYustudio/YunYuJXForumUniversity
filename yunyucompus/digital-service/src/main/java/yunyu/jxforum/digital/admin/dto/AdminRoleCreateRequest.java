package yunyu.jxforum.digital.admin.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新建角色入参。
 */
@Data
public class AdminRoleCreateRequest {

    @NotBlank(message = "角色标识不能为空")
    @Size(max = 32, message = "角色标识过长")
    @Pattern(regexp = "^[a-z][a-z0-9_]*$", message = "角色标识仅允许小写字母、数字与下划线")
    private String roleKey;

    @NotBlank(message = "角色名称不能为空")
    @Size(max = 64, message = "角色名称过长")
    private String roleName;

    @Size(max = 256, message = "描述过长")
    private String description;

    /** 权限菜单 key 数组。 */
    private List<String> permissions;

    /** 状态：active / disabled，缺省 active。 */
    private String status;
}
