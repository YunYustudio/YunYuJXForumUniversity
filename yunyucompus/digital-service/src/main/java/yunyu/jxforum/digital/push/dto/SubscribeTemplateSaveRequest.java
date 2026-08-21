package yunyu.jxforum.digital.push.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 订阅模板新增/编辑入参（编辑时字段为 null 表示不改）。
 */
@Data
public class SubscribeTemplateSaveRequest {

    @NotBlank(message = "订阅类型不能为空")
    @Size(max = 40, message = "订阅类型过长")
    private String subType;

    @NotBlank(message = "微信模板ID不能为空")
    @Size(max = 64, message = "模板ID过长")
    private String templateId;

    @Size(max = 128, message = "标题过长")
    private String title;

    @Size(max = 256, message = "说明过长")
    private String description;

    private Boolean enabled;
}
