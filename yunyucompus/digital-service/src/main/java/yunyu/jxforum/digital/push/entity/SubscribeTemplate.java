package yunyu.jxforum.digital.push.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 微信订阅消息模板（业务类型 ↔ 微信模板 ID 的映射）。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_subscribe_template")
public class SubscribeTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 业务类型标识，如 errand_accepted / post_replied。 */
    private String subType;

    /** 微信模板 ID。 */
    private String templateId;

    private String title;

    private String description;

    /** 是否启用。 */
    private Boolean enabled;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
