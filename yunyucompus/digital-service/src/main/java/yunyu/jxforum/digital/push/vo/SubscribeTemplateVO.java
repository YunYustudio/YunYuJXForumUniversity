package yunyu.jxforum.digital.push.vo;

import lombok.Data;
import yunyu.jxforum.digital.push.entity.SubscribeTemplate;

/**
 * 订阅模板出参。
 */
@Data
public class SubscribeTemplateVO {

    private Long id;
    private String subType;
    private String templateId;
    private String title;
    private String description;
    private Boolean enabled;
    private Long updatedAt;

    public static SubscribeTemplateVO of(SubscribeTemplate t) {
        if (t == null) {
            return null;
        }
        SubscribeTemplateVO vo = new SubscribeTemplateVO();
        vo.setId(t.getId());
        vo.setSubType(t.getSubType());
        vo.setTemplateId(t.getTemplateId());
        vo.setTitle(t.getTitle());
        vo.setDescription(t.getDescription());
        vo.setEnabled(Boolean.TRUE.equals(t.getEnabled()));
        vo.setUpdatedAt(t.getUpdatedAt());
        return vo;
    }
}
