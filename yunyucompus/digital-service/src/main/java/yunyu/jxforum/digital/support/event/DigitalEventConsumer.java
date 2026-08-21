package yunyu.jxforum.digital.support.event;

import java.time.Duration;
import java.util.Map;

import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamListener;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.digital.admin.entity.AdminUser;
import yunyu.jxforum.digital.admin.mapper.AdminUserMapper;
import yunyu.jxforum.digital.notification.service.NotificationService;
import yunyu.jxforum.digital.points.service.PointsService;
import yunyu.jxforum.digital.support.metrics.NotifyMetrics;
import yunyu.jxforum.digital.sysconfig.service.SysConfigService;

/**
 * core → digital 领域事件消费端（<b>Redis Streams</b>，消费组 {@link CommonConstants#STREAM_GROUP_DIGITAL}）。
 *
 * <p><b>不丢不重（《通知系统改造方案》§4.1 / §4.2）</b>：
 * <ul>
 *   <li><b>不丢</b>：{@link #onMessage} 处理成功才 {@code XACK}；业务处理失败<b>抛异常且不 ACK</b>，
 *       消息留在消费组 Pending 列表，由 {@code StreamPendingRecoveryJob} 定时 {@code XCLAIM} 重投，
 *       重投超限转入死信表（不会静默丢失）。</li>
 *   <li><b>毒消息隔离</b>：JSON 解析失败等不可恢复错误直接 ACK 丢弃 + 记 metrics，
 *       避免格式错误的消息永远卡在 Pending。</li>
 *   <li><b>不重</b>：通知类由 {@link NotificationService#create} 带 bizKey 落库，命中唯一索引静默跳过；
 *       积分类（post.published / campus.switched）沿用 Redis SET NX 幂等。</li>
 * </ul>
 *
 * <p>本类同时是 Phase B「补齐通知类型」的落点：新增 user.registered / post.moderated /
 * post.rejected / post.recalled / comment.deleted 五类消费；like/comment/reply/report 文案带操作人；
 * campus.switched 在扣费之外补发 campus_change 通知。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DigitalEventConsumer implements StreamListener<String, MapRecord<String, String, String>> {

    /** 发帖奖励积分。 */
    private static final int POST_REWARD = 10;
    /** 校区切换扣费积分。 */
    private static final int CAMPUS_SWITCH_FEE = 10;
    /** 幂等键 TTL：7 天。 */
    private static final Duration IDEM_TTL = Duration.ofDays(7);

    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;
    private final PointsService pointsService;
    private final StringRedisTemplate stringRedisTemplate;
    private final SysConfigService sysConfigService;
    private final AdminUserMapper adminUserMapper;
    private final NotifyMetrics notifyMetrics;

    /**
     * Streams 监听入口。成功→ACK；不可恢复错误→ACK 丢弃；业务失败→抛异常留 Pending。
     */
    @Override
    public void onMessage(MapRecord<String, String, String> record) {
        String streamKey = record.getStream();
        String channel = CommonConstants.channelOf(streamKey);
        Map<String, Object> payload;
        try {
            payload = parse(record);
        } catch (Exception parseEx) {
            // 毒消息：格式错误重投多少次都没用，直接 ACK 丢弃，避免卡住 Pending
            log.error("[EVENT] 事件体解析失败，已丢弃 stream={} id={} cause={}",
                    streamKey, record.getId(), parseEx.getMessage());
            notifyMetrics.fail(channel, NotifyMetrics.REASON_ERROR);
            ack(streamKey, record.getId());
            return;
        }
        try {
            dispatch(channel, payload);
            notifyMetrics.recordLatency(getLong(payload, "occurredAt"));
            ack(streamKey, record.getId());
        } catch (Exception e) {
            // 业务处理失败：不 ACK，留在 Pending，交给 StreamPendingRecoveryJob 重投（不丢）
            notifyMetrics.fail(channel, NotifyMetrics.REASON_ERROR);
            log.warn("[EVENT] 处理失败，保留 Pending 待重投 channel={} id={} cause={}",
                    channel, record.getId(), e.getMessage());
            throw e instanceof RuntimeException re ? re : new RuntimeException(e);
        }
    }

    /**
     * 重投复用入口：{@code StreamPendingRecoveryJob} 用 XCLAIM 抢到超时未 ACK 的消息后调用。
     *
     * <p>与 {@link #onMessage} 的区别：这里<b>不抛异常也不 ACK</b>，把成败以返回值交回给 Job，
     * 由 Job 决定「继续留 Pending 等下轮」还是「重投超限转死信」。
     *
     * @return {@code null} 表示处理成功（调用方应 ACK）；非空字符串为失败原因（写死信时用）
     */
    public String handleClaimed(MapRecord<String, String, String> record) {
        String channel = CommonConstants.channelOf(record.getStream());
        try {
            Map<String, Object> payload = parse(record);
            dispatch(channel, payload);
            notifyMetrics.recordLatency(getLong(payload, "occurredAt"));
            return null;
        } catch (Exception e) {
            log.warn("[EVENT] 重投处理仍失败 channel={} id={} cause={}", channel, record.getId(), e.getMessage());
            return e.getClass().getSimpleName() + ": " + e.getMessage();
        }
    }

    /**
     * 死信重放入口：直接用「频道 + 原始事件体 JSON」重新走一遍业务分发。
     *
     * <p>失败时<b>抛出异常</b>，由 {@code StreamPendingRecoveryJob} 累加死信记录的 retry_count。
     * 通知类消费带 bizKey 幂等，重放不会造成重复通知。
     */
    public void replay(String channel, String json) throws Exception {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("死信 payload 为空");
        }
        Map<String, Object> payload = objectMapper.readValue(json, new TypeReference<>() {
        });
        dispatch(channel, payload);
        notifyMetrics.recordLatency(getLong(payload, "occurredAt"));
    }

    private Map<String, Object> parse(MapRecord<String, String, String> record) throws Exception {
        String json = record.getValue().get(CommonConstants.STREAM_FIELD_PAYLOAD);
        if (json == null) {
            throw new IllegalArgumentException("缺少 payload 字段");
        }
        return objectMapper.readValue(json, new TypeReference<>() {
        });
    }

    /**
     * 业务分发。<b>处理失败必须抛异常</b>（供 Streams Pending 重投），不要在此吞掉。
     */
    private void dispatch(String channel, Map<String, Object> p) {
        switch (channel) {
            case CommonConstants.EVENT_POST_PUBLISHED -> onPostPublished(p);
            case CommonConstants.EVENT_POST_LIKED -> onPostLiked(p);
            case CommonConstants.EVENT_COMMENT_CREATED -> onCommentCreated(p);
            case CommonConstants.EVENT_CAMPUS_SWITCHED -> onCampusSwitched(p);
            case CommonConstants.EVENT_REPORT_HANDLED -> onReportHandled(p);
            case CommonConstants.EVENT_CONFIG_CHANGED -> onConfigChanged();
            case CommonConstants.EVENT_USER_REGISTERED -> onUserRegistered(p);
            case CommonConstants.EVENT_POST_MODERATED -> onPostModerated(p);
            case CommonConstants.EVENT_POST_REJECTED -> onPostRejected(p);
            case CommonConstants.EVENT_POST_RECALLED -> onPostRecalled(p);
            case CommonConstants.EVENT_COMMENT_DELETED -> onCommentDeleted(p);
            default -> { /* errand.* 等暂不消费 */ }
        }
    }

    /* ================================================================ 积分类（已有） */

    private void onPostPublished(Map<String, Object> p) {
        Long authorId = getLong(p, "authorId");
        Long postId = getLong(p, "postId");
        if (authorId == null || postId == null) {
            return;
        }
        String idemKey = CommonConstants.IDEM_PREFIX + "event:post_published:" + postId;
        if (!tryIdempotent(idemKey)) {
            log.info("[EVENT] 发帖奖励已处理，跳过 postId={}", postId);
            return;
        }
        try {
            pointsService.earn(authorId, POST_REWARD, "post", "post:" + postId, "发布帖子奖励+" + POST_REWARD);
        } catch (Exception e) {
            stringRedisTemplate.delete(idemKey);
            throw e;
        }
    }

    private void onCampusSwitched(Map<String, Object> p) {
        Long userId = getLong(p, "userId");
        if (userId == null) {
            return;
        }
        Long occurredAt = getLong(p, "occurredAt");
        String idemKey = CommonConstants.IDEM_PREFIX + "event:campus_switched:" + userId + ":"
                + (occurredAt != null ? occurredAt : System.currentTimeMillis());
        if (tryIdempotent(idemKey)) {
            try {
                pointsService.deduct(userId, CAMPUS_SWITCH_FEE, "campus_switch",
                        "campus:" + getLong(p, "campusId"), "切换校区扣费");
            } catch (Exception e) {
                // 余额不足等业务失败不阻断通知补发，但要释放幂等锁允许重试扣费
                stringRedisTemplate.delete(idemKey);
                log.warn("[EVENT] 校区切换扣费失败 userId={} cause={}", userId, e.getMessage());
            }
        } else {
            log.info("[EVENT] 校区切换扣费已处理，跳过 userId={}", userId);
        }
        // 补发 campus_change 通知（§5）：bizKey 带 occurredAt，同一次切换重投不重复
        String campusName = getStr(p, "campusName");
        String content = campusName != null ? "你已切换至 " + campusName : "你的校区已切换";
        notificationService.create(userId, "campus_change", "校区切换", content,
                null, null, null, null, null,
                "campus_change:" + userId + ":" + (occurredAt != null ? occurredAt : ""));
    }

    private void onConfigChanged() {
        stringRedisTemplate.delete(CommonConstants.CACHE_SYS_CONFIG);
        sysConfigService.refreshCache();
        log.info("[EVENT] config.changed → config:sysAll 缓存已失效");
    }

    /* ================================================================ 通知类（已有，改带 actorName） */

    private void onPostLiked(Map<String, Object> p) {
        Long authorId = getLong(p, "authorId");
        Long postId = getLong(p, "postId");
        Long actorId = getLong(p, "userId");
        if (authorId == null) {
            return;
        }
        // 不给自己点赞发通知
        if (authorId.equals(actorId)) {
            return;
        }
        String actorName = getStr(p, "actorName");
        String content = actorName != null ? actorName + " 赞了你的帖子" : "有人赞了你的帖子";
        notificationService.create(authorId, "like", "收到点赞", content,
                postId, null, null, actorId, actorName,
                "post_liked:" + postId + ":" + actorId);
    }

    private void onCommentCreated(Map<String, Object> p) {
        Long postAuthorId = getLong(p, "postAuthorId");
        Long postId = getLong(p, "postId");
        Long commentId = getLong(p, "commentId");
        Long replyToUserId = getLong(p, "replyToUserId");
        Long actorId = getLong(p, "authorId");
        String actorName = getStr(p, "actorName");
        // 通知楼主（评论者不是楼主本人）
        if (postAuthorId != null && !postAuthorId.equals(actorId)) {
            String content = actorName != null ? actorName + " 评论了你的帖子" : "有人评论了你的帖子";
            notificationService.create(postAuthorId, "comment", "收到评论", content,
                    postId, commentId, null, actorId, actorName,
                    "comment_created:" + commentId);
        }
        // 通知被回复人（既非楼主、也非自己回复自己）
        if (replyToUserId != null && !replyToUserId.equals(postAuthorId) && !replyToUserId.equals(actorId)) {
            String content = actorName != null ? actorName + " 回复了你的评论" : "有人回复了你的评论";
            notificationService.create(replyToUserId, "reply", "收到回复", content,
                    postId, commentId, null, actorId, actorName,
                    "reply:" + commentId);
        }
    }

    private void onReportHandled(Map<String, Object> p) {
        Long reporterId = getLong(p, "reporterId");
        Long reportId = getLong(p, "reportId");
        if (reporterId == null) {
            return;
        }
        Object resultObj = p.get("result");
        String result = resultObj != null ? String.valueOf(resultObj) : "举报已处理";
        Long actorId = getLong(p, "adminId");
        String actorName = resolveAdminName(p);
        notificationService.create(reporterId, "report", "举报已处理", result,
                null, null, reportId, actorId, actorName,
                "report_handled:" + reportId);
    }

    /* ================================================================ 通知类（新增，Phase B） */

    private void onUserRegistered(Map<String, Object> p) {
        Long userId = getLong(p, "userId");
        if (userId == null) {
            return;
        }
        notificationService.create(userId, "system", "欢迎加入蕴宇校园",
                "欢迎加入！完善个人资料可解锁更多权限，快去逛逛校园论坛吧～",
                null, null, null, null, null,
                "welcome:" + userId);
    }

    private void onPostModerated(Map<String, Object> p) {
        Long authorId = getLong(p, "authorId");
        Long postId = getLong(p, "postId");
        if (authorId == null) {
            return;
        }
        String reason = getStr(p, "reason");
        String status = getStr(p, "status");
        Long actorId = getLong(p, "adminId");
        String adminName = resolveAdminName(p);
        String action = "deleted".equals(status) ? "删除" : "下架";
        StringBuilder content = new StringBuilder("你的帖子已被");
        if (adminName != null) {
            content.append("管理员").append(adminName);
        } else {
            content.append("管理员");
        }
        content.append(action);
        if (reason != null && !reason.isBlank()) {
            content.append("：").append(reason);
        }
        notificationService.create(authorId, "post_moderated", "帖子被处理", content.toString(),
                postId, null, null, actorId, adminName,
                "post_moderated:" + postId + ":" + safe(getLong(p, "occurredAt")));
    }

    private void onPostRejected(Map<String, Object> p) {
        Long authorId = getLong(p, "authorId");
        Long postId = getLong(p, "postId");
        if (authorId == null) {
            return;
        }
        String reason = getStr(p, "reason");
        Long actorId = getLong(p, "adminId");
        String adminName = resolveAdminName(p);
        String content = "你的帖子被打回";
        if (reason != null && !reason.isBlank()) {
            content += "：" + reason;
        }
        content += "。可在「我的帖子」修改后重新发布。";
        notificationService.create(authorId, "post_rejected", "帖子被打回", content,
                postId, null, null, actorId, adminName,
                "post_rejected:" + postId + ":" + safe(getLong(p, "occurredAt")));
    }

    private void onPostRecalled(Map<String, Object> p) {
        Long authorId = getLong(p, "authorId");
        Long postId = getLong(p, "postId");
        if (authorId == null) {
            return;
        }
        String reason = getStr(p, "reason");
        String content = "你的帖子因涉嫌违反社区规范，已被平台自动撤回";
        if (reason != null && !reason.isBlank()) {
            content += "：" + reason;
        }
        content += "。如有异议可发起申诉。";
        // 平台机审，无操作人
        notificationService.create(authorId, "post_recalled", "帖子被平台撤回", content,
                postId, null, null, null, "平台",
                "post_recalled:" + postId + ":" + safe(getLong(p, "occurredAt")));
    }

    private void onCommentDeleted(Map<String, Object> p) {
        Long authorId = getLong(p, "authorId");
        Long commentId = getLong(p, "commentId");
        Long postId = getLong(p, "postId");
        if (authorId == null) {
            return;
        }
        String reason = getStr(p, "reason");
        Long actorId = getLong(p, "adminId");
        String adminName = resolveAdminName(p);
        StringBuilder content = new StringBuilder("你的评论已被");
        content.append(adminName != null ? "管理员" + adminName : "管理员").append("删除");
        if (reason != null && !reason.isBlank()) {
            content.append("：").append(reason);
        }
        notificationService.create(authorId, "comment_deleted", "评论被删除", content.toString(),
                postId, commentId, null, actorId, adminName,
                "comment_deleted:" + commentId + ":" + safe(getLong(p, "occurredAt")));
    }

    /* ================================================================ 辅助 */

    /**
     * 解析操作人昵称：优先取 payload 里 core 已带的 {@code adminName}（前台论坛管理员是 core 用户，
     * core 能查昵称）；缺失时用 {@code adminId} 回查 digital 后台账号 {@link AdminUser#getDisplayName()}
     * （后台管理员账号在 digital 库，core 查不到，只能这里兜底）。
     */
    private String resolveAdminName(Map<String, Object> p) {
        String fromPayload = getStr(p, "adminName");
        if (fromPayload != null && !fromPayload.isBlank()) {
            return fromPayload;
        }
        Long adminId = getLong(p, "adminId");
        if (adminId == null) {
            return null;
        }
        try {
            AdminUser admin = adminUserMapper.selectOne(Wrappers.<AdminUser>lambdaQuery()
                    .eq(AdminUser::getId, adminId)
                    .last("limit 1"));
            return admin != null ? admin.getDisplayName() : null;
        } catch (Exception e) {
            log.debug("[EVENT] 查询管理员昵称失败 adminId={} cause={}", adminId, e.getMessage());
            return null;
        }
    }

    private void ack(String streamKey, RecordId id) {
        try {
            stringRedisTemplate.opsForStream().acknowledge(streamKey, CommonConstants.STREAM_GROUP_DIGITAL, id);
        } catch (Exception e) {
            // ACK 失败：消息留在 Pending，recovery job 会兜底，不影响正确性
            log.debug("[EVENT] ACK 失败 stream={} id={} cause={}", streamKey, id, e.getMessage());
        }
    }

    private boolean tryIdempotent(String key) {
        return Boolean.TRUE.equals(stringRedisTemplate.opsForValue().setIfAbsent(key, "1", IDEM_TTL));
    }

    private String safe(Long v) {
        return v == null ? "" : String.valueOf(v);
    }

    private String getStr(Map<String, Object> p, String key) {
        Object v = p.get(key);
        return v == null ? null : String.valueOf(v);
    }

    private Long getLong(Map<String, Object> p, String key) {
        Object v = p.get(key);
        if (v == null) {
            return null;
        }
        if (v instanceof Number n) {
            return n.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(v));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
