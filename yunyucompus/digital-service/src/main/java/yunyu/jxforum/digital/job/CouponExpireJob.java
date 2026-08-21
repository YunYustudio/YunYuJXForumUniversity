package yunyu.jxforum.digital.job;

import java.time.Duration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.digital.coupon.service.CouponService;

/**
 * 优惠券过期扫描（设计文档 第七章，每小时一次）。
 *
 * <p>{@code status=available AND expired_at < now} → 置 {@code expired}。
 *
 * <p>过期只是把展示状态落到库里——核销链路本身已经会校验有效期，
 * 所以这个任务晚跑一小时不会导致过期券被用掉，只影响"我的卡包"里的分组。
 *
 * <p>使用 Redis 分布式锁防止多实例并发执行。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "yunyu.job.enabled", havingValue = "true", matchIfMissing = true)
public class CouponExpireJob {

    /** 单批条数。 */
    private static final int BATCH = 500;
    /** 单次任务最多跑几批。 */
    private static final int MAX_ROUNDS = 20;
    /** 分布式锁 TTL。 */
    private static final Duration LOCK_TTL = Duration.ofMinutes(5);

    private final CouponService couponService;
    private final StringRedisTemplate stringRedisTemplate;

    @Scheduled(cron = "${yunyu.job.coupon-expire-cron:0 5 * * * *}")
    public void run() {
        String lockKey = CommonConstants.LOCK_PREFIX + "job:coupon_expire";
        if (!Boolean.TRUE.equals(stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", LOCK_TTL))) {
            log.info("[JOB] 优惠券过期扫描：另一实例正在执行，跳过");
            return;
        }
        int total = 0;
        int rounds = 0;
        try {
            while (rounds++ < MAX_ROUNDS) {
                int done = couponService.expireScan(BATCH);
                if (done <= 0) {
                    break;
                }
                total += done;
            }
        } catch (Exception e) {
            log.error("[JOB] 优惠券过期扫描异常，已处理 {} 张", total, e);
            return;
        } finally {
            stringRedisTemplate.delete(lockKey);
        }
        if (total > 0) {
            log.info("[JOB] 优惠券过期扫描完成：{} 张券置为 expired", total);
        }
    }
}
