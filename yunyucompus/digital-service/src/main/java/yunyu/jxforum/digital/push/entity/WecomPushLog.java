package yunyu.jxforum.digital.push.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 企业微信推送流水（只追加）。
 * <p>去重依据：同一 {@code channel + chat_id + post_id} 已存在 {@code success} 或 {@code error}（结果不确定）时不再重发，
 * 只有明确 {@code failed} 才允许重试，避免"发成功了但记成失败"导致刷屏。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_wecom_push_log")
public class WecomPushLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 渠道：wecom_pusher（机器人渠道已下线，保留历史取值）。 */
    private String channel;

    /** success / failed / error（error = 结果不确定，按已发送处理）。 */
    private String status;

    private Long postId;

    private String chatId;

    private String title;

    private String errorMessage;

    /** 请求数据（JSON 文本）。 */
    private String requestData;

    /** 响应数据（JSON 文本）。 */
    private String responseData;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
}
