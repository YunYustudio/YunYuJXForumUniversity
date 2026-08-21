package yunyu.jxforum.digital.push.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 内部触发单帖企微推送入参。
 * <p>不传 {@code chatId} 时按帖子的学校/校区匹配全部启用绑定群；传了则只推该群（便于补推）。
 */
@Data
public class WecomPushRequest {

    @NotNull(message = "帖子ID不能为空")
    private Long postId;

    private String chatId;

    /** 忽略去重强制重推（补推场景，谨慎使用）。 */
    private Boolean force = Boolean.FALSE;
}
