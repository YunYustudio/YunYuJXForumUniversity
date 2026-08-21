package yunyu.jxforum.core.user.vo;

import lombok.Data;

/**
 * 用户推送联系方式（内部接口专用）。
 * <p>{@code openId} 属敏感字段，仅通过 {@code /api/internal/**} 暴露给 digital-service 下发订阅消息，
 * 严禁出现在任何面向小程序的出参里。
 */
@Data
public class UserContactVO {

    private Long userId;

    private String openId;

    private String nickname;

    private String avatar;
}
