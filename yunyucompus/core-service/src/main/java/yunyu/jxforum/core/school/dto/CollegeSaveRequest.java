package yunyu.jxforum.core.school.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 院系新增/修改入参（后台）。
 */
@Data
@Schema(description = "院系保存入参")
public class CollegeSaveRequest {

    @Schema(description = "所属学校ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "学校ID不能为空")
    private Long schoolId;

    @Schema(description = "院系名称（同校下唯一）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "院系名称不能为空")
    @Size(max = 128, message = "院系名称最长 128 字")
    private String name;

    @Schema(description = "排序")
    private Integer sort;
}
