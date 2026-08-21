package yunyu.jxforum.core.post.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台审核帖子入参（设计文档 6.3：写 core 库 post.status，小程序端读库即见）。
 */
@Data
@Schema(description = "后台审核帖子入参")
public class AdminPostStatusRequest {

    @Schema(description = "目标状态：published / pending / blocked / deleted",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "状态不能为空")
    private String status;

    @Schema(description = "处理原因，写入 moderation_reason")
    @Size(max = 256, message = "处理原因最多 256 字")
    private String reason;
}
