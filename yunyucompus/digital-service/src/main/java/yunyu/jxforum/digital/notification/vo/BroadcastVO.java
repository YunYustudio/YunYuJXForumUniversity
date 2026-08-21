package yunyu.jxforum.digital.notification.vo;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import lombok.Data;

import yunyu.jxforum.digital.notification.entity.NotificationBroadcast;

/**
 * 公告视图（后台 / 小程序端共用）。
 */
@Data
public class BroadcastVO {

    private Long id;
    private String title;
    private String content;
    private Integer enabled;
    private Long schoolId;
    private Long campusId;
    private Long createdAt;
    private Long updatedAt;
    /** 时间人类可读（ISO，Asia/Shanghai），便于前端直显。 */
    private String createdAtText;
    private String updatedAtText;

    public static BroadcastVO of(NotificationBroadcast b) {
        if (b == null) {
            return null;
        }
        BroadcastVO vo = new BroadcastVO();
        vo.setId(b.getId());
        vo.setTitle(b.getTitle());
        vo.setContent(b.getContent());
        vo.setEnabled(b.getEnabled());
        vo.setSchoolId(b.getSchoolId());
        vo.setCampusId(b.getCampusId());
        vo.setCreatedAt(b.getCreatedAt());
        vo.setUpdatedAt(b.getUpdatedAt());
        ZoneId z = ZoneId.of("Asia/Shanghai");
        if (b.getCreatedAt() != null) {
            vo.setCreatedAtText(LocalDateTime.ofInstant(Instant.ofEpochMilli(b.getCreatedAt()), z).toString());
        }
        if (b.getUpdatedAt() != null) {
            vo.setUpdatedAtText(LocalDateTime.ofInstant(Instant.ofEpochMilli(b.getUpdatedAt()), z).toString());
        }
        return vo;
    }
}
