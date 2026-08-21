package yunyu.jxforum.digital.notification.vo;

import lombok.Data;

import yunyu.jxforum.digital.notification.entity.Notification;

/**
 * 通知视图。
 */
@Data
public class NotificationVO {

    private Long id;
    private Long receiverId;
    private String notifyType;
    private String title;
    private String content;
    private Long relatedPostId;
    private Long relatedCommentId;
    private Long relatedReportId;
    /** 操作人ID（平台机审等无操作人场景为 null）。 */
    private Long actorId;
    /** 操作人昵称，前端可用于头像/昵称展示。 */
    private String actorName;
    private Integer isRead;
    private Long createdAt;

    public static NotificationVO of(Notification n) {
        if (n == null) {
            return null;
        }
        NotificationVO vo = new NotificationVO();
        vo.setId(n.getId());
        vo.setReceiverId(n.getReceiverId());
        vo.setNotifyType(n.getNotifyType());
        vo.setTitle(n.getTitle());
        vo.setContent(n.getContent());
        vo.setRelatedPostId(n.getRelatedPostId());
        vo.setRelatedCommentId(n.getRelatedCommentId());
        vo.setRelatedReportId(n.getRelatedReportId());
        vo.setActorId(n.getActorId());
        vo.setActorName(n.getActorName());
        vo.setIsRead(n.getIsRead());
        vo.setCreatedAt(n.getCreatedAt());
        return vo;
    }
}
