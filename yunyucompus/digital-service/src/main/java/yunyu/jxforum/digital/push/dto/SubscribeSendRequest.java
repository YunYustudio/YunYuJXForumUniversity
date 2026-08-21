package yunyu.jxforum.digital.push.dto;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 内部下发订阅消息入参（core → digital）。
 */
@Data
public class SubscribeSendRequest {

    @NotNull(message = "用户ID不能为空")
    private Long userId;

    @NotBlank(message = "订阅类型不能为空")
    private String subType;

    /**
     * 可选：调用方（core）已持有 openid 时直接带上，digital 就不用再回查一次 core，
     * 少一次 HTTP 往返也少一个失败点。不传则由 digital 通过内部接口查。
     */
    private String openid;

    /** 微信模板数据，形如 {@code {"thing1": "取件成功"}}。 */
    private Map<String, Object> data;

    /** 点击消息跳转的小程序页面。 */
    private String page;
}
