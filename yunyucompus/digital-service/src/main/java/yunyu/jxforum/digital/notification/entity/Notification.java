package yunyu.jxforum.digital.notification.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 站内通知（点赞/评论/回复/系统/校区变更/举报/管理员处置）。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_notification")
public class Notification {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long receiverId;
    /**
     * 类型：like / comment / reply / system / campus_change / report
     * / post_moderated / post_rejected / post_recalled / comment_deleted。
     */
    private String notifyType;
    private String title;
    private String content;
    private Long relatedPostId;
    private Long relatedCommentId;
    private Long relatedReportId;
    /** 操作人ID（点赞/评论/处理人/管理员），平台机审为 null。 */
    private Long actorId;
    /** 操作人昵称，文案点名用（如"张三 赞了你的帖子"）。 */
    private String actorName;
    /**
     * 业务幂等键（如 {@code post_liked:{postId}:{actorId}}）。
     * <p>与 receiver_id 组成唯一索引 {@code uk_receiver_biz}，是"同一动作只发一条"的兜底保证。
     */
    private String bizKey;
    /** 0 未读 / 1 已读。 */
    private Integer isRead;
    private Long readAt;
    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
    private Long deletedAt;
}
