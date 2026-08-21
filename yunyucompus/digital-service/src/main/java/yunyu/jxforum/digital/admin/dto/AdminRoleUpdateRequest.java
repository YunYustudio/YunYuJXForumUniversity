package yunyu.jxforum.digital.admin.dto;

import java.util.List;

import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 编辑角色入参：字段为 null 表示不改。内置角色不允许改 {@code roleKey}，故此处不开放该字段。
 */
@Data
public class AdminRoleUpdateRequest {

    @Size(max = 64, message = "角色名称过长")
    private String roleName;

    @Size(max = 256, message = "描述过长")
    private String description;

    private List<String> permissions;

    /** 状态：active / disabled。 */
    private String status;
}
