package yunyu.jxforum.core.post.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 论坛管理员打回帖子入参（设计文档 6.3 衍生：前台 campus_admin 操作）。
 */
@Data
@Schema(description = "论坛管理员打回帖子入参")
public class RejectPostRequest {

    @Schema(description = "打回原因，作者可在「我的帖子」中看到并据此修改",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "打回原因不能为空")
    @Size(max = 256, message = "打回原因最多 256 字")
    private String reason;
}
