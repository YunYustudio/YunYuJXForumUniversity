package yunyu.jxforum.core.support.event;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.redis.connection.stream.RecordId;
import org.springframework.data.redis.connection.stream.StreamRecords;
import org.springframework.data.redis.core.StreamOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;

/**
 * 领域事件发布（core → digital，<b>Redis Streams</b>）。
 * <p>《ARCHITECTURE.md》ADR-002：跨服务只做事件通知，<b>不做 HTTP 互调主流程</b>；
 * digital 消费失败不回滚 core 事务，因此这里所有异常都吞掉只记日志——发布失败可接受，主链路不可断。
 *
 * <p><b>为什么从 Pub/Sub 换成 Streams（《通知系统改造方案》§4.1）</b>：Pub/Sub 是"发了就忘"，
 * digital 重启 / Redis 抖动 / 消费抛异常都会静默丢通知。Streams 自带持久化 + 消费组 + ACK +
 * Pending 重投 + 死信，是"不丢不重"的最小代价方案（仍是同一台 Redis，零新增基础设施）。
 *
 * <p>Stream key 统一 {@code stream:<channel>}，事件体放在单字段 {@code payload}（JSON 字符串），
 * 每次写入后按 {@link CommonConstants#STREAM_MAX_LEN} 做近似裁剪，防止 Redis 内存无界增长。
 * <p>频道常量见 {@code CommonConstants.EVENT_*}。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DomainEventPublisher {

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 发布事件。
     *
     * @param channel 频道（{@code CommonConstants.EVENT_*}）
     * @param payload 事件体，建议用 {@link #payload(Object...)} 构造
     */
    public void publish(String channel, Map<String, Object> payload) {
        try {
            Map<String, Object> body = new LinkedHashMap<>(payload);
            body.putIfAbsent("event", channel);
            body.putIfAbsent("occurredAt", System.currentTimeMillis());
            String json = objectMapper.writeValueAsString(body);

            String streamKey = CommonConstants.streamKey(channel);
            StreamOperations<String, String, String> ops = stringRedisTemplate.opsForStream();
            RecordId id = ops.add(StreamRecords.mapBacked(Map.of(CommonConstants.STREAM_FIELD_PAYLOAD, json))
                    .withStreamKey(streamKey));
            // 近似裁剪（XTRIM ~ MAXLEN）：O(1) 级别开销，只保留最近 N 条，历史消息已被消费组消费完
            try {
                ops.trim(streamKey, CommonConstants.STREAM_MAX_LEN, true);
            } catch (Exception trimEx) {
                log.debug("[EVENT] stream 裁剪失败（忽略）key={} cause={}", streamKey, trimEx.getMessage());
            }
            if (log.isDebugEnabled()) {
                log.debug("[EVENT] publish {} id={} -> {}", streamKey, id, body);
            }
        } catch (Exception e) {
            log.warn("[EVENT] 发布失败（已忽略，不影响主流程）channel={} cause={}", channel, e.getMessage());
        }
    }

    /**
     * 便捷构造事件体：{@code payload("postId", 1L, "authorId", 2L)}。
     */
    public static Map<String, Object> payload(Object... kv) {
        if (kv.length % 2 != 0) {
            throw new IllegalArgumentException("事件参数必须成对出现");
        }
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            map.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return map;
    }
}
