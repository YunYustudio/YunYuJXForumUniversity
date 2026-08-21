package yunyu.jxforum.core.board.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 板块新增/修改入参（后台）。
 */
@Data
@Schema(description = "板块保存入参")
public class BoardSaveRequest {

    @Schema(description = "板块标题", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "板块标题不能为空")
    @Size(max = 64, message = "板块标题最长 64 字")
    private String title;

    @Schema(description = "板块描述")
    @Size(max = 255, message = "板块描述最长 255 字")
    private String description;

    @Schema(description = "板块标识key（唯一，字母数字下划线）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "板块标识不能为空")
    @Pattern(regexp = "^[A-Za-z0-9_-]{1,32}$", message = "板块标识只能是字母/数字/下划线/中划线，最长 32 位")
    private String boardKey;

    @Schema(description = "图标URL")
    @Size(max = 256, message = "图标URL最长 256 字")
    private String icon;

    @Schema(description = "主题色")
    @Size(max = 20, message = "主题色最长 20 字")
    private String color;

    @Schema(description = "封面URL")
    @Size(max = 256, message = "封面URL最长 256 字")
    private String cover;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "是否启用：1 启用 0 停用")
    private Integer enabled;
}
