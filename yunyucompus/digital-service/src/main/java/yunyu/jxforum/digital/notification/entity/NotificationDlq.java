package yunyu.jxforum.digital.notification.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 通知死信（《通知系统改造方案》§9.2）。
 *
 * <p>Streams Pending 重投超过上限的消息落到这张表，交给
 * {@code StreamPendingRecoveryJob} 定时重放或人工排查——消息不会凭空消失。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_notification_dlq")
public class NotificationDlq {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 原频道（事件名，如 post.liked）。 */
    private String channel;
    /** 原始事件体 JSON。 */
    private String payload;
    /** 失败原因（截断到 512 字符内）。 */
    private String errorMsg;
    /** 已重试次数（含 Streams 重投 + 死信重放）。 */
    private Integer retryCount;
    private Long createdAt;
}
