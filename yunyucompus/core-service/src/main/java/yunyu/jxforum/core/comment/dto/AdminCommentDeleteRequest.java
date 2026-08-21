package yunyu.jxforum.core.comment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台删除评论入参。
 */
@Data
@Schema(description = "后台删除评论入参")
public class AdminCommentDeleteRequest {

    @Schema(description = "处理原因，会写入 moderation_reason")
    @Size(max = 256, message = "处理原因最多 256 字")
    private String reason;
}
