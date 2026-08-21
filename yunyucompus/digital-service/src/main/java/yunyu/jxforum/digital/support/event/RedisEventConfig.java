package yunyu.jxforum.digital.support.event;

import java.time.Duration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.data.redis.stream.StreamMessageListenerContainer.StreamMessageListenerContainerOptions;

import lombok.extern.slf4j.Slf4j;

/**
 * Redis Streams 监听容器（digital 消费 core 事件，《通知系统改造方案》§4.1）。
 *
 * <p><b>为什么从 Pub/Sub 换成 Streams：</b>Pub/Sub"发了就忘"，digital 重启 / Redis 抖动 /
 * 消费抛异常都会静默丢通知。Streams 有持久化 + 消费组 + ACK + Pending 重投 + 死信，
 * 还是同一台 Redis，零新增基础设施。
 *
 * <p><b>这里只造容器，不订阅、不启动：</b>建消费组和 {@code XREADGROUP} 都要连 Redis，
 * 放在容器刷新阶段做，Redis 没起就会拖垮整个 ApplicationContext——积分、优惠券、签到这些
 * 完全不依赖 Redis 的主链路会被一个"可降级的通知消费端"拽着一起死。
 * 订阅与启动统一交给 {@link RedisEventContainerStarter} 在后台反复尝试（沿用原 autoStartup=false 的设计取舍）。
 *
 * <p><b>手动 ACK：</b>订阅走 {@code container.receive(...)}（autoAcknowledge=false），
 * 处理成功才 XACK；失败的消息留在 Pending，由 {@link StreamPendingRecoveryJob} 兜底重投。
 */
@Slf4j
@Configuration
public class RedisEventConfig {

    /** 单次 XREADGROUP 拉取条数。 */
    private static final int BATCH_SIZE = 16;
    /** 阻塞读超时：兼顾实时性与空转开销。 */
    private static final Duration POLL_TIMEOUT = Duration.ofSeconds(2);

    @Bean(destroyMethod = "stop")
    public StreamMessageListenerContainer<String, MapRecord<String, String, String>> eventStreamContainer(
            RedisConnectionFactory connectionFactory) {
        StreamMessageListenerContainerOptions<String, MapRecord<String, String, String>> options =
                StreamMessageListenerContainerOptions.builder()
                        .batchSize(BATCH_SIZE)
                        .pollTimeout(POLL_TIMEOUT)
                        // 轮询线程里的异常（Redis 断连、NOGROUP、监听器抛出的业务异常）只记日志；
                        // 订阅会被取消，由看门狗 30s 后重建——天然退避，不会打成热循环
                        .errorHandler(t -> log.warn("[EVENT] Streams 轮询异常（订阅将由看门狗重建）：{}",
                                t.getMessage()))
                        .build();
        return StreamMessageListenerContainer.create(connectionFactory, options);
    }
}
