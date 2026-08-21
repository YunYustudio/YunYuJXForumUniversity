package yunyu.jxforum.digital.support.metrics;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Component;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;

/**
 * 通知链路监控指标（《通知系统改造方案》§7）。
 *
 * <p>直接复用现成 Actuator（{@code management.endpoints.web.exposure.include} 已含 {@code metrics}），
 * 无需接入 Prometheus 也能通过 {@code /actuator/metrics/{name}} 查看：
 * <ul>
 *   <li>{@code notify_sent_total{type}} —— 通知成功落库数（按类型）</li>
 *   <li>{@code notify_fail_total{channel,reason}} —— 处理失败数（消费异常/限流丢弃/重复跳过）</li>
 *   <li>{@code notify_latency_seconds} —— 事件发生 → 通知落库的端到端耗时</li>
 *   <li>{@code notify_dlq_total{channel}} —— 进入死信表的消息数（关键告警项）</li>
 *   <li>{@code notify_retry_total{channel}} —— Pending 重投次数</li>
 * </ul>
 *
 * <p>告警建议：{@code notify_dlq_total} 与 {@code notify_fail_total} 出现非零增长即告警
 * （死信写入、Streams 重投超限属于"通知已经丢了"，必须人工介入）。
 */
@Slf4j
@Component
public class NotifyMetrics {

    /** 失败原因：消费处理抛异常。 */
    public static final String REASON_ERROR = "error";
    /** 失败原因：命中用户级限流被丢弃。 */
    public static final String REASON_RATE_LIMITED = "rate_limited";
    /** 失败原因：命中幂等唯一索引，重复消息跳过（属预期行为，仅做观测）。 */
    public static final String REASON_DUPLICATE = "duplicate";

    private final MeterRegistry registry;
    private final Timer latencyTimer;

    public NotifyMetrics(MeterRegistry registry) {
        this.registry = registry;
        this.latencyTimer = Timer.builder("notify_latency_seconds")
                .description("事件发生到通知落库的端到端耗时")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(registry);
    }

    /** 通知成功落库。 */
    public void sent(String notifyType) {
        Counter.builder("notify_sent_total")
                .description("通知成功落库数")
                .tag("type", notifyType == null ? "unknown" : notifyType)
                .register(registry)
                .increment();
    }

    /** 通知失败/丢弃（限流、重复、异常）。 */
    public void fail(String channelOrType, String reason) {
        Counter.builder("notify_fail_total")
                .description("通知处理失败或丢弃数")
                .tag("channel", channelOrType == null ? "unknown" : channelOrType)
                .tag("reason", reason)
                .register(registry)
                .increment();
    }

    /** Pending 消息重投。 */
    public void retried(String channel) {
        Counter.builder("notify_retry_total")
                .description("Streams Pending 重投次数")
                .tag("channel", channel == null ? "unknown" : channel)
                .register(registry)
                .increment();
    }

    /** 写入死信表（关键告警项）。 */
    public void dlq(String channel) {
        Counter.builder("notify_dlq_total")
                .description("进入死信表的消息数")
                .tag("channel", channel == null ? "unknown" : channel)
                .register(registry)
                .increment();
        log.error("[ALERT][NOTIFY] 消息重投超限已转入死信表，需人工介入 channel={}", channel);
    }

    /**
     * 记录端到端延迟。
     *
     * @param occurredAt 事件发生时间戳（ms），为 null 或异常值时跳过
     */
    public void recordLatency(Long occurredAt) {
        if (occurredAt == null || occurredAt <= 0) {
            return;
        }
        long cost = System.currentTimeMillis() - occurredAt;
        if (cost < 0) {
            return;
        }
        latencyTimer.record(Duration.ofMillis(cost));
    }

    /** 记录一段耗时（纳秒）。 */
    public void recordLatencyNanos(long nanos) {
        if (nanos > 0) {
            latencyTimer.record(nanos, TimeUnit.NANOSECONDS);
        }
    }
}
