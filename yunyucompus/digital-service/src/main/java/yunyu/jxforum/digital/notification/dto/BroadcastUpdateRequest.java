package yunyu.jxforum.digital.notification.dto;

import lombok.Data;

/**
 * 公告更新请求（管理后台，全字段可选）。
 */
@Data
public class BroadcastUpdateRequest {

    private String title;
    private String content;
    /** 是否启用。 */
    private Boolean enabled;
    /** 所属学校ID，传 null 表示保持原值；传具体值覆盖。 */
    private Long schoolId;
    /** 所属校区ID。 */
    private Long campusId;
}
