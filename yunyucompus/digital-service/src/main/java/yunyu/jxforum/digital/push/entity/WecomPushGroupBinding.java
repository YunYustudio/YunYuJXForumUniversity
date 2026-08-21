package yunyu.jxforum.digital.push.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 企微推送群绑定（含水位线）。
 * <p>{@code pushFromAt} 是水位线：只推该时间之后创建的帖子，新绑定的群不会被历史帖刷屏。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_wecom_push_group_binding")
public class WecomPushGroupBinding {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 推送渠道，默认 wecom_pusher。 */
    private String channel;

    /** 群名称 / 群 ID。 */
    private String chatId;

    private Long schoolId;

    private Long campusId;

    private Boolean enabled;

    /** 水位线：仅推送此时间之后创建的帖子。 */
    private Long pushFromAt;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
