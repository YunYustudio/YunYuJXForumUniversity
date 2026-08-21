package yunyu.jxforum.digital.support.event;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.data.redis.stream.Subscription;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;

/**
 * Redis Streams 事件消费看门狗。
 *
 * <p>{@link RedisEventConfig} 只负责造容器，"建消费组 + 订阅 + 启动"这些需要连 Redis 的活儿全在这里，
 * 每 30 秒执行一次：
 * <ol>
 *   <li><b>建消费组</b>：{@code XGROUP CREATE stream:<channel> digital-cg $ MKSTREAM}，
 *       已存在（BUSYGROUP）视为成功；Redis 没起则本轮跳过，下轮再来。</li>
 *   <li><b>启动容器</b>并为每个频道注册订阅（手动 ACK 模式）。</li>
 *   <li><b>补订阅</b>：轮询线程出错时 Spring Data Redis 会取消该订阅，这里检测到失效就重建——
 *       Redis 中途重启、消费组被误删都能自愈，不需要人去重启 digital-service。</li>
 * </ol>
 *
 * <p>日志按指数退避打印（第 1、2、4、8… 次失败才 warn），否则本地没装 Redis 时控制台会被刷满。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisEventContainerStarter {

    private final StreamMessageListenerContainer<String, MapRecord<String, String, String>> eventStreamContainer;
    private final DigitalEventConsumer digitalEventConsumer;
    private final StringRedisTemplate stringRedisTemplate;

    /** 频道 → 订阅句柄，用于探活与重建。 */
    private final Map<String, Subscription> subscriptions = new ConcurrentHashMap<>();
    /** 连续失败次数，成功后归零。 */
    private final AtomicInteger failures = new AtomicInteger();
    /** 是否已经成功订阅过，用于区分"首次接上"和"断线重连"的日志措辞。 */
    private volatile boolean everStarted = false;
    /** 消费者名（实例标识）：主机名 + 进程号，便于在 XPENDING 里定位是哪个实例卡住了。 */
    private final String consumerName = buildConsumerName();

    @Scheduled(initialDelay = 3_000L, fixedDelay = 30_000L)
    public void ensureListening() {
        try {
            // 1) 消费组必须先存在，否则 XREADGROUP 会一直 NOGROUP
            for (String channel : CommonConstants.EVENT_CHANNELS) {
                ensureGroup(channel);
            }
            // 2) 容器只需启动一次
            if (!eventStreamContainer.isRunning()) {
                eventStreamContainer.start();
            }
            // 3) 补齐 / 重建失效订阅
            int rebuilt = 0;
            for (String channel : CommonConstants.EVENT_CHANNELS) {
                Subscription existing = subscriptions.get(channel);
                if (existing != null && existing.isActive()) {
                    continue;
                }
                if (existing != null) {
                    try {
                        eventStreamContainer.remove(existing);
                    } catch (Exception ignore) {
                        // 已经取消的订阅移除失败无所谓
                    }
                }
                subscriptions.put(channel, subscribe(channel));
                rebuilt++;
            }

            int failed = failures.getAndSet(0);
            if (!everStarted) {
                everStarted = true;
                log.info("[EVENT] Redis Streams 事件消费已启动（consumer={}，订阅 {} 个频道）",
                        consumerName, subscriptions.size());
            } else if (rebuilt > 0) {
                log.info("[EVENT] Redis Streams 订阅已恢复 {} 个（此前连续失败 {} 次）", rebuilt, failed);
            }
        } catch (Exception e) {
            int n = failures.incrementAndGet();
            if (isPowerOfTwo(n)) {
                log.warn("[EVENT] Redis Streams 事件消费启动失败（第 {} 次），服务其余功能不受影响：{}",
                        n, e.getMessage());
            }
        }
    }

    /**
     * 建消费组（幂等）。
     * <p>{@code MKSTREAM=true}：stream 还没有任何消息时也能把组建出来，避免"先有鸡还是先有蛋"。
     * <p>起始位点用 {@code $}（latest）：组只在首次创建时生效一次，之后组自己记录 last-delivered-id，
     * 服务宕机期间堆积的消息重启后照样能读到，不会丢。
     */
    private void ensureGroup(String channel) {
        String streamKey = CommonConstants.streamKey(channel);
        try {
            stringRedisTemplate.execute((RedisCallback<Object>) connection -> {
                connection.streamCommands().xGroupCreate(
                        streamKey.getBytes(StandardCharsets.UTF_8),
                        CommonConstants.STREAM_GROUP_DIGITAL,
                        ReadOffset.latest(),
                        true);
                return null;
            });
            log.info("[EVENT] 消费组已创建 stream={} group={}", streamKey, CommonConstants.STREAM_GROUP_DIGITAL);
        } catch (Exception e) {
            String msg = String.valueOf(e.getMessage());
            if (msg.contains("BUSYGROUP")) {
                // 组已存在：正常路径（每轮看门狗都会走到这里）
                return;
            }
            throw e;
        }
    }

    /** 注册一个频道的订阅（消费组 + 手动 ACK）。 */
    private Subscription subscribe(String channel) {
        String streamKey = CommonConstants.streamKey(channel);
        return eventStreamContainer.receive(
                Consumer.from(CommonConstants.STREAM_GROUP_DIGITAL, consumerName),
                // ReadOffset.lastConsumed() == ">"：只取本组还没投递过的新消息，
                // 已投递未 ACK 的由 StreamPendingRecoveryJob 用 XCLAIM 兜底
                StreamOffset.create(streamKey, ReadOffset.lastConsumed()),
                digitalEventConsumer);
    }

    private static String buildConsumerName() {
        try {
            return "digital-" + InetAddress.getLocalHost().getHostName()
                    + "-" + ProcessHandle.current().pid();
        } catch (Exception e) {
            return "digital-" + UUID.randomUUID().toString().substring(0, 8);
        }
    }

    private static boolean isPowerOfTwo(int n) {
        return n > 0 && (n & (n - 1)) == 0;
    }
}
