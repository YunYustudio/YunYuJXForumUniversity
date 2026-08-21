package yunyu.jxforum.core.support.lock;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

/**
 * Redis 分布式锁（SET NX EX 抢占 + Lua 脚本释放，防误删）。
 *
 * <p><b>默认 fail-closed</b>：获取不到锁直接抛 {@link ResultCode#COMMON_IDEMPOTENT_REPEAT}，
 * 绝不在并发下放行资金操作（与幂等拦截器不同，后者 Redis 不可用会放行，不能用于资金硬保证）。</p>
 *
 * <p>典型用法：把"确认收货 / 自动确认"两个入口用同一 orderId 锁串行化，杜绝并发双出款。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisDistributedLock {

    private static final RedisScript<Long> RELEASE_SCRIPT = RedisScript.of(
            "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate stringRedisTemplate;

    public <T> T tryWithLock(String key, long leaseSeconds, Supplier<T> action) {
        String value = UUID.randomUUID().toString();
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(key, value, Duration.ofSeconds(leaseSeconds));
        if (Boolean.FALSE.equals(acquired)) {
            throw BizException.of(ResultCode.COMMON_IDEMPOTENT_REPEAT);
        }
        try {
            return action.get();
        } finally {
            stringRedisTemplate.execute(RELEASE_SCRIPT, List.of(key), value);
        }
    }

    public void tryWithLock(String key, long leaseSeconds, Runnable action) {
        tryWithLock(key, leaseSeconds, () -> {
            action.run();
            return null;
        });
    }
}
