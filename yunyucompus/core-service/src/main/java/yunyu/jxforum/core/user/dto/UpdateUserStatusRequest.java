package yunyu.jxforum.core.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台变更用户状态入参。
 */
@Data
@Schema(description = "后台变更用户状态入参")
public class UpdateUserStatusRequest {

    @Schema(description = "目标状态 active/disabled/banned", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "状态必填")
    @Pattern(regexp = "^(active|disabled|banned)$", message = "状态只能是 active/disabled/banned")
    private String status;

    @Schema(description = "操作原因（留痕用）")
    @Size(max = 256, message = "原因过长")
    private String reason;
}
