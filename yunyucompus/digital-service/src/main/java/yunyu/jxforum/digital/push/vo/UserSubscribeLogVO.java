package yunyu.jxforum.digital.push.vo;

import lombok.Data;
import yunyu.jxforum.digital.push.entity.UserSubscribeLog;

/**
 * 订阅流水出参。
 */
@Data
public class UserSubscribeLogVO {

    private Long id;
    private Long userId;
    private String subType;
    private String templateId;
    private String sendStatus;
    private Integer errcode;
    private String errmsg;
    private Long sentAt;
    private Long createdAt;

    public static UserSubscribeLogVO of(UserSubscribeLog log) {
        if (log == null) {
            return null;
        }
        UserSubscribeLogVO vo = new UserSubscribeLogVO();
        vo.setId(log.getId());
        vo.setUserId(log.getUserId());
        vo.setSubType(log.getSubType());
        vo.setTemplateId(log.getTemplateId());
        vo.setSendStatus(log.getSendStatus());
        vo.setErrcode(log.getErrcode());
        vo.setErrmsg(log.getErrmsg());
        vo.setSentAt(log.getSentAt());
        vo.setCreatedAt(log.getCreatedAt());
        return vo;
    }
}
