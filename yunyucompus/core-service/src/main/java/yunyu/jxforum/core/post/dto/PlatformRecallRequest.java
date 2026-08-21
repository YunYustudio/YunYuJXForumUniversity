package yunyu.jxforum.core.post.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 平台撤回帖子入参（《通知系统改造方案》§5「平台撤回(机审下架)」）。
 *
 * <p>与打回 / 后台审核的区别：撤回不署名管理员，原因会原样出现在作者收到的通知里，
 * 所以必填——用户至少要知道自己因为什么被撤稿，否则申诉无从谈起。
 */
@Data
@Schema(description = "平台撤回帖子入参")
public class PlatformRecallRequest {

    @Schema(description = "撤回原因，会展示给作者", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "撤回原因不能为空")
    @Size(max = 256, message = "撤回原因最多 256 字")
    private String reason;
}
