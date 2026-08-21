package yunyu.jxforum.digital.push.vo;

import lombok.Data;
import yunyu.jxforum.digital.push.entity.WecomPushGroupBinding;

/**
 * 企微群绑定出参。
 */
@Data
public class WecomGroupBindingVO {

    private Long id;
    private String channel;
    private String chatId;
    private Long schoolId;
    private Long campusId;
    private Boolean enabled;
    private Long pushFromAt;
    private Long createdAt;
    private Long updatedAt;

    public static WecomGroupBindingVO of(WecomPushGroupBinding b) {
        if (b == null) {
            return null;
        }
        WecomGroupBindingVO vo = new WecomGroupBindingVO();
        vo.setId(b.getId());
        vo.setChannel(b.getChannel());
        vo.setChatId(b.getChatId());
        vo.setSchoolId(b.getSchoolId());
        vo.setCampusId(b.getCampusId());
        vo.setEnabled(Boolean.TRUE.equals(b.getEnabled()));
        vo.setPushFromAt(b.getPushFromAt());
        vo.setCreatedAt(b.getCreatedAt());
        vo.setUpdatedAt(b.getUpdatedAt());
        return vo;
    }
}
