package yunyu.jxforum.digital.notification.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 公告创建请求（管理后台）。
 */
@Data
public class BroadcastCreateRequest {

    @NotBlank
    private String title;

    private String content;

    /** 是否启用，默认 true。 */
    private Boolean enabled = true;

    /** 所属学校ID，空=全局公告。 */
    private Long schoolId;

    /** 所属校区ID，空=不限定校区。 */
    private Long campusId;
}
