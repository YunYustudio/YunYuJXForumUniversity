package yunyu.jxforum.core.school.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 学校新增/修改入参（后台）。
 */
@Data
@Schema(description = "学校保存入参")
public class SchoolSaveRequest {

    @Schema(description = "学校名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "学校名称不能为空")
    @Size(max = 128, message = "学校名称最长 128 字")
    private String name;

    @Schema(description = "学校编码（唯一，可空）")
    @Size(max = 32, message = "学校编码最长 32 字")
    private String code;

    @Schema(description = "排序，越小越靠前")
    private Integer sort;

    @Schema(description = "是否启用：1 启用 0 停用")
    private Integer enabled;
}
