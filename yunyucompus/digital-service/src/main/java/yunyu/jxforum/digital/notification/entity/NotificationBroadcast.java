package yunyu.jxforum.digital.notification.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 平台公告（运营后台发布）。
 * <p>school_id / campus_id 同时为空 = 全局公告，所有用户看到同一内容；
 * 仅 school_id 有 = 该校全部校区；两者都有 = 定向该校该校区。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_notification_broadcast")
public class NotificationBroadcast {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 公告标题。 */
    private String title;

    /** 公告内容（长文本）。 */
    private String content;

    /** 是否启用：1启用 0停用。 */
    private Integer enabled;

    /** 所属学校ID，空=全局公告。 */
    private Long schoolId;

    /** 所属校区ID，空=不限定校区（配合 schoolId 可定向该校全部校区）。 */
    private Long campusId;

    private Long createdAt;
    private Long updatedAt;
    /** 软删除时间（毫秒），非空表示已删除。 */
    private Long deletedAt;
}
