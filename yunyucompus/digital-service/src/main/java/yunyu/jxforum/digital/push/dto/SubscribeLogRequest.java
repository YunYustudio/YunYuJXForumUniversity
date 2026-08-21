package yunyu.jxforum.digital.push.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 小程序端上报订阅授权结果。
 * <p>{@code accepted=false}（用户点了拒绝）直接落 rejected，不占用发送额度。
 */
@Data
public class SubscribeLogRequest {

    @NotBlank(message = "订阅类型不能为空")
    @Size(max = 40, message = "订阅类型过长")
    private String subType;

    /** 用户是否同意，缺省视为同意。 */
    private Boolean accepted = Boolean.TRUE;
}
