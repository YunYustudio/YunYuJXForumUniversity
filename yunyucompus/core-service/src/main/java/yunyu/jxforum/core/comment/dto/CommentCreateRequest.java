package yunyu.jxforum.core.comment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发评论入参。
 * <p>{@code rootId} 不由前端传：服务端根据 {@code parentId} 自行推导，防止前端把层级传错造成孤儿数据。
 */
@Data
@Schema(description = "发评论入参")
public class CommentCreateRequest {

    @Schema(description = "评论内容", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "评论内容不能为空")
    @Size(max = 1024, message = "评论最多 1024 字")
    private String content;

    @Schema(description = "被回复的评论ID；为空表示发一级评论")
    private Long parentId;
}
