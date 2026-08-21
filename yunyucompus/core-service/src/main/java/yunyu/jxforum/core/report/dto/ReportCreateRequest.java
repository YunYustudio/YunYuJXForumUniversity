package yunyu.jxforum.core.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 提交举报入参。
 * <p>{@code reason} 只收编码不收自由文本，具体描述放 {@code description}，
 * 否则后台没法按原因聚合统计。
 */
@Data
@Schema(description = "提交举报入参")
public class ReportCreateRequest {

    @Schema(description = "举报对象类型：post / comment", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "举报对象类型不能为空")
    private String targetType;

    @Schema(description = "举报对象ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "举报对象ID不能为空")
    private Long targetId;

    @Schema(description = "举报原因编码：spam / porn / illegal / abuse / other",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "举报原因不能为空")
    private String reason;

    @Schema(description = "补充说明")
    @Size(max = 512, message = "补充说明最多 512 字")
    private String description;
}
