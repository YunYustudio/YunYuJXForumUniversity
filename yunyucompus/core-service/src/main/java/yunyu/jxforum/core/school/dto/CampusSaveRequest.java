package yunyu.jxforum.core.school.dto;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 校区新增/修改入参（后台）。
 */
@Data
@Schema(description = "校区保存入参")
public class CampusSaveRequest {

    @Schema(description = "所属学校ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "学校ID不能为空")
    private Long schoolId;

    @Schema(description = "校区名称（同校下唯一）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "校区名称不能为空")
    @Size(max = 128, message = "校区名称最长 128 字")
    private String name;

    @Schema(description = "地理位置")
    @Size(max = 256, message = "地理位置最长 256 字")
    private String location;

    @Schema(description = "纬度(gcj02)")
    private BigDecimal latitude;

    @Schema(description = "经度(gcj02)")
    private BigDecimal longitude;

    @Schema(description = "跑腿客服二维码地址")
    @Size(max = 512, message = "二维码地址最长 512 字")
    private String runnerServiceQr;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "是否启用：1 启用 0 停用")
    private Integer enabled;
}
