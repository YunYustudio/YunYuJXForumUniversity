package yunyu.jxforum.core.school.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 专业新增/修改入参（后台）。
 */
@Data
@Schema(description = "专业保存入参")
public class MajorSaveRequest {

    @Schema(description = "所属院系ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "院系ID不能为空")
    private Long collegeId;

    @Schema(description = "专业名称（同院系下唯一）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "专业名称不能为空")
    @Size(max = 128, message = "专业名称最长 128 字")
    private String name;

    @Schema(description = "排序")
    private Integer sort;
}
