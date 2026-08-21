package yunyu.jxforum.digital.notification.service.impl;

import java.time.Duration;
import java.time.Instant;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.digital.notification.entity.Notification;
import yunyu.jxforum.digital.notification.mapper.NotificationMapper;
import yunyu.jxforum.digital.notification.service.NotificationService;
import yunyu.jxforum.digital.notification.vo.NotificationVO;
import yunyu.jxforum.digital.support.metrics.NotifyMetrics;

/**
 * 通知服务实现（《通知系统改造方案》§4.2 / §4.3 / §7）。
 *
 * <p>三条硬保证：
 * <ol>
 *   <li><b>不重</b>：带 {@code bizKey} 落库，命中唯一索引 {@code uk_receiver_biz} 时捕获
 *       {@link DuplicateKeyException} 静默跳过——跨进程、跨重启都有效，比 Redis SET NX 更稳。</li>
 *   <li><b>不刷屏</b>：每用户令牌桶 {@code rate:notify:{userId}}（60 条/分钟），超阈值丢弃并记 metrics。</li>
 *   <li><b>小红点不扫表</b>：Redis 计数器 {@code notify:unread:{userId}}，
 *       create 时 INCR、markRead 时 DECR、markAllRead 时置 0；计数缺失回退 COUNT 并回填。</li>
 * </ol>
 *
 * <p>所有 Redis 操作都包了 try/catch：Redis 挂了只影响小红点数字的即时性（可回退 COUNT），
 * 绝不能让通知落库或已读操作失败。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    /** 单用户每分钟最多接收的通知条数（防风暴/防刷屏）。 */
    private static final int RATE_LIMIT_PER_MINUTE = 60;
    /** 限流窗口。 */
    private static final Duration RATE_WINDOW = Duration.ofMinutes(1);
    /** 未读计数缓存 TTL：30 天（活跃用户会不断被刷新，冷用户过期后回退 COUNT 重建）。 */
    private static final Duration UNREAD_TTL = Duration.ofDays(30);

    private final NotificationMapper notificationMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final NotifyMetrics notifyMetrics;

    @Override
    public PageResult<NotificationVO> list(Long userId, Integer unread, int page, int size) {
        // unread：null=全部，1=仅未读，0=仅已读。先判空再映射，
        // 避免三元表达式对 null 拆箱（unread == 1 会把 null Integer 拆成 int → NPE）
        Integer isRead = unread == null ? null : (unread == 1 ? 0 : 1);
        Page<Notification> p = notificationMapper.selectPage(Page.of(page, size),
                Wrappers.<Notification>lambdaQuery()
                        .eq(Notification::getReceiverId, userId)
                        .eq(isRead != null, Notification::getIsRead, isRead)
                        .orderByDesc(Notification::getCreatedAt));
        return PageResult.of(p.getRecords().stream().map(NotificationVO::of).toList(),
                p.getTotal(), page, size);
    }

    @Override
    public long unreadCount(Long userId) {
        if (userId == null) {
            return 0L;
        }
        String key = unreadKey(userId);
        try {
            String cached = stringRedisTemplate.opsForValue().get(key);
            if (cached != null) {
                long n = Long.parseLong(cached);
                return Math.max(n, 0L);
            }
        } catch (Exception e) {
            log.debug("[NOTIFY] 读未读计数失败，回退 COUNT userId={} cause={}", userId, e.getMessage());
        }
        // 计数缺失（首次访问 / Redis 重启 / TTL 过期）：回退扫表并回填
        long db = notificationMapper.selectCount(Wrappers.<Notification>lambdaQuery()
                .eq(Notification::getReceiverId, userId)
                .eq(Notification::getIsRead, 0));
        setUnread(userId, db);
        return db;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long userId, Long id) {
        Notification n = notificationMapper.selectById(id);
        if (n == null || !userId.equals(n.getReceiverId())) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND);
        }
        boolean wasUnread = n.getIsRead() == null || n.getIsRead() == 0;
        if (!wasUnread) {
            return;
        }
        n.setIsRead(1);
        n.setReadAt(Instant.now().toEpochMilli());
        notificationMapper.updateById(n);
        decrUnread(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAllRead(Long userId) {
        notificationMapper.update(null, Wrappers.<Notification>lambdaUpdate()
                .eq(Notification::getReceiverId, userId)
                .eq(Notification::getIsRead, 0)
                .set(Notification::getIsRead, 1)
                .set(Notification::getReadAt, Instant.now().toEpochMilli()));
        setUnread(userId, 0L);
    }

    /**
     * 创建通知。
     *
     * <p><b>刻意不加 {@code @Transactional}</b>：这里只有一条 INSERT，且要在方法内部吞掉
     * {@link DuplicateKeyException}。若包在事务里，捕获后事务已被标记 rollback-only，
     * 反而会在提交阶段抛 UnexpectedRollbackException。
     */
    @Override
    public void create(Long receiverId, String notifyType, String title, String content,
                       Long relatedPostId, Long relatedCommentId, Long relatedReportId,
                       Long actorId, String actorName, String bizKey) {
        if (receiverId == null) {
            return;
        }
        // 限流：超过阈值直接丢弃该条通知（宁可少发，不能把用户消息中心刷爆）
        if (!tryAcquire(receiverId)) {
            notifyMetrics.fail(notifyType, NotifyMetrics.REASON_RATE_LIMITED);
            log.warn("[NOTIFY] 命中限流已丢弃 receiverId={} type={} bizKey={}", receiverId, notifyType, bizKey);
            return;
        }

        Notification n = new Notification();
        n.setReceiverId(receiverId);
        n.setNotifyType(notifyType);
        n.setTitle(title);
        n.setContent(content);
        n.setRelatedPostId(relatedPostId);
        n.setRelatedCommentId(relatedCommentId);
        n.setRelatedReportId(relatedReportId);
        n.setActorId(actorId);
        n.setActorName(actorName);
        n.setBizKey(bizKey);
        n.setIsRead(0);
        n.setCreatedAt(Instant.now().toEpochMilli());
        try {
            notificationMapper.insert(n);
        } catch (DuplicateKeyException dup) {
            // 命中 uk_receiver_biz：同一动作的重复消息（Streams 重投 / 用户重复点击），属预期
            notifyMetrics.fail(notifyType, NotifyMetrics.REASON_DUPLICATE);
            log.info("[NOTIFY] 重复通知已跳过 receiverId={} bizKey={}", receiverId, bizKey);
            return;
        }
        incrUnread(receiverId);
        notifyMetrics.sent(notifyType);
    }

    /* ---------------- 未读计数（Redis） ---------------- */

    private String unreadKey(Long userId) {
        return CommonConstants.CACHE_NOTIFY_UNREAD + userId;
    }

    private void incrUnread(Long userId) {
        try {
            String key = unreadKey(userId);
            Long v = stringRedisTemplate.opsForValue().increment(key);
            if (v != null && v == 1L) {
                stringRedisTemplate.expire(key, UNREAD_TTL);
            }
        } catch (Exception e) {
            log.debug("[NOTIFY] 未读计数 INCR 失败（忽略）userId={} cause={}", userId, e.getMessage());
        }
    }

    private void decrUnread(Long userId) {
        try {
            String key = unreadKey(userId);
            Long v = stringRedisTemplate.opsForValue().decrement(key);
            // 兜底：计数与库不一致时（如历史数据、Redis 重建）减到负数直接归零
            if (v != null && v < 0L) {
                stringRedisTemplate.opsForValue().set(key, "0", UNREAD_TTL);
            }
        } catch (Exception e) {
            log.debug("[NOTIFY] 未读计数 DECR 失败（忽略）userId={} cause={}", userId, e.getMessage());
        }
    }

    private void setUnread(Long userId, long value) {
        try {
            stringRedisTemplate.opsForValue()
                    .set(unreadKey(userId), String.valueOf(Math.max(value, 0L)), UNREAD_TTL);
        } catch (Exception e) {
            log.debug("[NOTIFY] 未读计数写入失败（忽略）userId={} cause={}", userId, e.getMessage());
        }
    }

    /* ---------------- 用户级限流 ---------------- */

    /**
     * 每用户令牌桶：{@code rate:notify:{userId}}，窗口 1 分钟内最多 {@link #RATE_LIMIT_PER_MINUTE} 条。
     * <p>Redis 不可用时<b>放行</b>（宁可多发，不能因为限流组件挂了就把通知全丢）。
     */
    private boolean tryAcquire(Long receiverId) {
        try {
            String key = CommonConstants.RATE_PREFIX + "notify:" + receiverId;
            Long count = stringRedisTemplate.opsForValue().increment(key);
            if (count == null) {
                return true;
            }
            if (count == 1L) {
                stringRedisTemplate.expire(key, RATE_WINDOW);
            }
            return count <= RATE_LIMIT_PER_MINUTE;
        } catch (Exception e) {
            log.debug("[NOTIFY] 限流检查失败，放行 receiverId={} cause={}", receiverId, e.getMessage());
            return true;
        }
    }
}
