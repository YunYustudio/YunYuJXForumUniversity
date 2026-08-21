package yunyu.jxforum.digital.notification.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.notification.vo.NotificationVO;

/**
 * 通知服务：未读列表 / 未读计数 / 标记已读 / 创建（供事件消费端调用）。
 */
public interface NotificationService {

    /** 通知列表（unread=1 仅未读）。 */
    PageResult<NotificationVO> list(Long userId, Integer unread, int page, int size);

    /**
     * 未读通知条数（《通知系统改造方案》§4.3）。
     * <p>优先读 Redis 计数器 {@code notify:unread:{userId}}；缺失时回退 {@code COUNT(*)} 并回填。
     */
    long unreadCount(Long userId);

    /** 标记单条已读（校验归属，防越权）。 */
    void markRead(Long userId, Long id);

    /** 标记全部已读。 */
    void markAllRead(Long userId);

    /**
     * 创建通知（旧签名，向后兼容：无操作人、无幂等键）。
     * <p>新代码请用 {@link #create(Long, String, String, String, Long, Long, Long, Long, String, String)}。
     */
    default void create(Long receiverId, String notifyType, String title, String content,
                        Long relatedPostId, Long relatedCommentId, Long relatedReportId) {
        create(receiverId, notifyType, title, content, relatedPostId, relatedCommentId, relatedReportId,
                null, null, null);
    }

    /**
     * 创建通知（完整签名）。
     *
     * @param actorId   操作人ID（平台机审传 null）
     * @param actorName 操作人昵称（文案点名用）
     * @param bizKey    业务幂等键，如 {@code post_liked:{postId}:{actorId}}；命中唯一索引则静默跳过
     */
    void create(Long receiverId, String notifyType, String title, String content,
                Long relatedPostId, Long relatedCommentId, Long relatedReportId,
                Long actorId, String actorName, String bizKey);
}
