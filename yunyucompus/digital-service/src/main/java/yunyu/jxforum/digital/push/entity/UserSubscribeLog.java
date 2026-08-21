package yunyu.jxforum.digital.push.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 订阅消息发送流水（只追加）。
 * <p>用户在小程序点「允许」后先落一条 {@code pending}（视为一次可用额度），
 * 实际下发时更新为 success / failed / rejected。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_user_subscribe_log")
public class UserSubscribeLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String subType;

    private String templateId;

    /** 推送数据（JSON 文本）。 */
    private String payload;

    /** pending / success / failed / rejected。 */
    private String sendStatus;

    private Integer errcode;

    private String errmsg;

    private Long sentAt;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
}
