package yunyu.jxforum.digital.push.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 企微群绑定新增/编辑入参。
 * <p>不传 {@code pushFromAt} 时以「当前时间」作为水位线，保证新群不被历史帖刷屏。
 */
@Data
public class WecomGroupBindingSaveRequest {

    /** 渠道，缺省 wecom_pusher。 */
    @Size(max = 20, message = "渠道过长")
    private String channel;

    @NotBlank(message = "群聊标识不能为空")
    @Size(max = 128, message = "群聊标识过长")
    private String chatId;

    @NotNull(message = "学校ID不能为空")
    private Long schoolId;

    @NotNull(message = "校区ID不能为空")
    private Long campusId;

    private Boolean enabled;

    /** 水位线（ms），null = 以创建时刻为准。 */
    private Long pushFromAt;
}
