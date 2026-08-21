package yunyu.jxforum.digital.job;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Range;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.PendingMessage;
import org.springframework.data.redis.connection.stream.PendingMessages;
import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.core.StreamOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.digital.notification.entity.NotificationDlq;
import yunyu.jxforum.digital.notification.mapper.NotificationDlqMapper;
import yunyu.jxforum.digital.support.event.DigitalEventConsumer;
import yunyu.jxforum.digital.support.metrics.NotifyMetrics;

/**
 * Redis Streams 未确认消息重投 + 死信兜底（《通知系统改造方案》§4.1）。
 *
 * <p>Streams 相比 Pub/Sub 的核心价值就在这个类：消息投递后必须 {@code XACK} 才算处理完，
 * 否则一直挂在消费组的 Pending 列表里。本任务就是那个「捡漏的」：
 * <ol>
 *   <li><b>重投</b>（每分钟）：{@code XPENDING} 找出 idle 超过 {@link #MIN_IDLE} 的消息
 *       —— 消费失败、或消费者进程中途挂掉都会留在这里 —— 用 {@code XCLAIM} 把所有权抢到
 *       {@link #RECOVERY_CONSUMER} 名下重新处理一遍。成功即 ACK。</li>
 *   <li><b>转死信</b>：同一条消息投递次数达到 {@link #MAX_DELIVERY} 仍失败，
 *       写入 {@code notification_dlq} 并 ACK。<b>ACK 是为了不让一条毒消息把队列堵死</b>，
 *       消息本身没丢，已经落到死信表里了。</li>
 *   <li><b>死信重放</b>（每 10 分钟）：死信表里的记录再自动试 {@link #DLQ_MAX_RETRY} 次
 *       （数据库抖动、下游短暂不可用这类问题往往自己就好了），成功则删除该行；
 *       超限的留在表里等人工排查。</li>
 * </ol>
 *
 * <p><b>幽灵 Pending</b>：{@code XADD} 时按 {@code MAXLEN} 裁剪过的老消息，实体已被删除但 Pending
 * 条目还在，{@code XCLAIM} 拿不回内容。这类直接 ACK 清掉，否则会永远堆在 XPENDING 里。
 *
 * <p>多实例部署时用 Redis 锁串行执行：重投本身是抢占式的（XCLAIM 会转移所有权），
 * 多个实例同时扫只会互相抢消息、放大重复处理，没有好处。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "yunyu.job.enabled", havingValue = "true", matchIfMissing = true)
public class StreamPendingRecoveryJob {

    /** 消息 idle 超过这个时长才重投：给正常消费留出充足处理时间，避免把正在处理的消息抢走。 */
    private static final Duration MIN_IDLE = Duration.ofSeconds(60);
    /** 同一条消息最多投递几次，超过转死信。 */
    private static final long MAX_DELIVERY = 5L;
    /** 单频道单轮最多扫多少条 Pending。 */
    private static final int SCAN_BATCH = 100;
    /** 重投消费者名：在 XPENDING 里一眼能认出是补偿通道处理的。 */
    private static final String RECOVERY_CONSUMER = "digital-recovery";
    /** 死信单轮重放条数。 */
    private static final int DLQ_REPLAY_BATCH = 50;
    /** 死信自动重放上限，超过只留人工处理。 */
    private static final int DLQ_MAX_RETRY = 10;
    /** error_msg 列长度上限（varchar 512）。 */
    private static final int ERROR_MSG_MAX = 500;
    /** 分布式锁 TTL。 */
    private static final Duration LOCK_TTL = Duration.ofMinutes(2);

    private final StringRedisTemplate stringRedisTemplate;
    private final DigitalEventConsumer digitalEventConsumer;
    private final NotificationDlqMapper notificationDlqMapper;
    private final NotifyMetrics notifyMetrics;

    /* ============================================================ 1. Pending 重投 */

    @Scheduled(cron = "${yunyu.job.stream-recovery-cron:15 * * * * *}")
    public void recoverPending() {
        String lockKey = CommonConstants.LOCK_PREFIX + "job:stream_recovery";
        if (!tryLock(lockKey)) {
            return;
        }
        int recovered = 0;
        int dlq = 0;
        try {
            for (String channel : CommonConstants.EVENT_CHANNELS) {
                int[] r = recoverChannel(channel);
                recovered += r[0];
                dlq += r[1];
            }
        } catch (Exception e) {
            // Redis 未启动时这里会规律性抛异常，降级到 debug，不刷屏
            log.debug("[JOB] Streams 重投扫描异常：{}", e.getMessage());
            return;
        } finally {
            unlock(lockKey);
        }
        if (recovered > 0 || dlq > 0) {
            log.info("[JOB] Streams 重投完成：恢复 {} 条，转死信 {} 条", recovered, dlq);
        }
    }

    /**
     * 处理单个频道的 Pending。
     *
     * @return [恢复成功数, 转死信数]
     */
    private int[] recoverChannel(String channel) {
        String streamKey = CommonConstants.streamKey(channel);
        StreamOperations<String, String, String> ops = stringRedisTemplate.opsForStream();

        PendingMessages pending;
        try {
            pending = ops.pending(streamKey, CommonConstants.STREAM_GROUP_DIGITAL, Range.unbounded(), SCAN_BATCH);
        } catch (Exception e) {
            // stream / 消费组还不存在（NOGROUP）：看门狗会建，这里静默跳过
            return new int[] { 0, 0 };
        }
        if (pending == null || pending.isEmpty()) {
            return new int[] { 0, 0 };
        }

        // 只处理 idle 够久的，正在被别的消费者处理的不去打扰
        List<RecordId> ids = new ArrayList<>();
        Map<String, Long> deliveryCounts = new HashMap<>();
        for (PendingMessage pm : pending) {
            if (pm.getElapsedTimeSinceLastDelivery().compareTo(MIN_IDLE) < 0) {
                continue;
            }
            ids.add(pm.getId());
            deliveryCounts.put(pm.getIdAsString(), pm.getTotalDeliveryCount());
        }
        if (ids.isEmpty()) {
            return new int[] { 0, 0 };
        }

        List<MapRecord<String, String, String>> claimed = ops.claim(
                streamKey, CommonConstants.STREAM_GROUP_DIGITAL, RECOVERY_CONSUMER,
                MIN_IDLE, ids.toArray(new RecordId[0]));

        int recovered = 0;
        int dlqCount = 0;
        Set<String> handled = new HashSet<>();
        if (claimed != null) {
            for (MapRecord<String, String, String> record : claimed) {
                String idStr = record.getId().getValue();
                handled.add(idStr);
                long delivery = deliveryCounts.getOrDefault(idStr, 1L);
                notifyMetrics.retried(channel);

                String failure = digitalEventConsumer.handleClaimed(record);
                if (failure == null) {
                    ack(streamKey, record.getId());
                    recovered++;
                } else if (delivery >= MAX_DELIVERY) {
                    // 重投到头了：先落死信表，落成功才 ACK——顺序反了就真丢消息了
                    if (toDlq(channel, record, failure, (int) delivery)) {
                        ack(streamKey, record.getId());
                        dlqCount++;
                    }
                }
                // 其余情况：保留 Pending，下一轮继续重投
            }
        }
        // XCLAIM 没返回内容的 id：原消息已被 MAXLEN 裁剪，Pending 里只剩幽灵条目，清掉
        for (RecordId id : ids) {
            if (!handled.contains(id.getValue())) {
                log.warn("[JOB] Pending 消息实体已不存在（疑似被 MAXLEN 裁剪），清理 stream={} id={}",
                        streamKey, id);
                notifyMetrics.fail(channel, NotifyMetrics.REASON_ERROR);
                ack(streamKey, id);
            }
        }
        return new int[] { recovered, dlqCount };
    }

    /** 写死信表。 */
    private boolean toDlq(String channel, MapRecord<String, String, String> record, String reason, int retryCount) {
        try {
            NotificationDlq dlq = new NotificationDlq();
            dlq.setChannel(channel);
            dlq.setPayload(record.getValue().get(CommonConstants.STREAM_FIELD_PAYLOAD));
            dlq.setErrorMsg(truncate(reason));
            dlq.setRetryCount(retryCount);
            dlq.setCreatedAt(System.currentTimeMillis());
            notificationDlqMapper.insert(dlq);
            notifyMetrics.dlq(channel);
            return true;
        } catch (Exception e) {
            // 死信都写不进去（库挂了）：不 ACK，留 Pending 下轮再试，绝不静默丢消息
            log.error("[JOB] 写死信表失败，消息保留在 Pending channel={} id={}", channel, record.getId(), e);
            return false;
        }
    }

    /* ============================================================ 2. 死信重放 */

    @Scheduled(cron = "${yunyu.job.dlq-replay-cron:0 */10 * * * *}")
    public void replayDlq() {
        String lockKey = CommonConstants.LOCK_PREFIX + "job:dlq_replay";
        if (!tryLock(lockKey)) {
            return;
        }
        int ok = 0;
        int fail = 0;
        try {
            List<NotificationDlq> rows = notificationDlqMapper.selectList(Wrappers.<NotificationDlq>lambdaQuery()
                    .lt(NotificationDlq::getRetryCount, DLQ_MAX_RETRY)
                    .orderByAsc(NotificationDlq::getId)
                    .last("limit " + DLQ_REPLAY_BATCH));
            if (rows == null || rows.isEmpty()) {
                return;
            }
            for (NotificationDlq row : rows) {
                try {
                    digitalEventConsumer.replay(row.getChannel(), row.getPayload());
                    notificationDlqMapper.deleteById(row.getId());
                    ok++;
                } catch (Exception e) {
                    NotificationDlq update = new NotificationDlq();
                    update.setId(row.getId());
                    update.setRetryCount((row.getRetryCount() == null ? 0 : row.getRetryCount()) + 1);
                    update.setErrorMsg(truncate(e.getClass().getSimpleName() + ": " + e.getMessage()));
                    notificationDlqMapper.updateById(update);
                    fail++;
                }
            }
        } catch (Exception e) {
            log.error("[JOB] 死信重放异常", e);
            return;
        } finally {
            unlock(lockKey);
        }
        if (ok > 0 || fail > 0) {
            log.info("[JOB] 死信重放完成：成功 {} 条，仍失败 {} 条", ok, fail);
        }
    }

    /* ============================================================ 辅助 */

    private boolean tryLock(String lockKey) {
        try {
            return Boolean.TRUE.equals(stringRedisTemplate.opsForValue().setIfAbsent(lockKey, "1", LOCK_TTL));
        } catch (Exception e) {
            // Redis 不可用时整个任务没意义，直接放弃本轮
            return false;
        }
    }

    private void unlock(String lockKey) {
        try {
            stringRedisTemplate.delete(lockKey);
        } catch (Exception ignore) {
            // 锁有 TTL，删失败也会自动过期
        }
    }

    private void ack(String streamKey, RecordId id) {
        try {
            stringRedisTemplate.opsForStream().acknowledge(streamKey, CommonConstants.STREAM_GROUP_DIGITAL, id);
        } catch (Exception e) {
            log.debug("[JOB] ACK 失败 stream={} id={} cause={}", streamKey, id, e.getMessage());
        }
    }

    private String truncate(String s) {
        if (s == null) {
            return null;
        }
        return s.length() <= ERROR_MSG_MAX ? s : s.substring(0, ERROR_MSG_MAX);
    }
}
