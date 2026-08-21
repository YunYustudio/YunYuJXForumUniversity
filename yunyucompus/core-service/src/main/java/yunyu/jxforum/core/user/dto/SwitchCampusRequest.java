package yunyu.jxforum.core.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 切换校区入参。
 */
@Data
@Schema(description = "切换校区入参")
public class SwitchCampusRequest {

    @Schema(description = "目标校区 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "校区ID必填")
    private Long campusId;

    private Long schoolId;
}
