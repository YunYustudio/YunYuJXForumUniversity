package yunyu.jxforum.core.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台处理举报入参。
 */
@Data
@Schema(description = "后台处理举报入参")
public class AdminReportHandleRequest {

    @Schema(description = "处理结果：processing-处理中 / resolved-已处理 / rejected-已驳回",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "处理结果不能为空")
    private String status;

    @Schema(description = "处理备注")
    @Size(max = 256, message = "处理备注最多 256 字")
    private String handleNote;
}
