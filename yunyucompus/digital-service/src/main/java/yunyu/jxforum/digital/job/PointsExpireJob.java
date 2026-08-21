package yunyu.jxforum.digital.job;

import java.time.Duration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.digital.points.service.PointsService;

/**
 * 积分过期扫描（设计文档 第七章，每日一次）。
 *
 * <p>分批循环调用 {@link PointsService#expireScan(int)}，每批一个独立事务：
 * 积分过期是全量扫历史流水，一个大事务会把 {@code points_record} 锁到天亮。
 *
 * <p>{@link #MAX_ROUNDS} 是熔断而不是业务上限——正常增量几轮就扫完了，
 * 真跑满说明积压异常或有脏数据（例如 expiry_time 写成了 0），此时宁可留到下一天
 * 也不让定时任务无限空转。
 *
 * <p>使用 Redis 分布式锁防止多实例并发执行，TTL 10 分钟覆盖单轮最长执行时间。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "yunyu.job.enabled", havingValue = "true", matchIfMissing = true)
public class PointsExpireJob {

    /** 单批条数。 */
    private static final int BATCH = 200;
    /** 单次任务最多跑几批，防止脏数据导致死循环。 */
    private static final int MAX_ROUNDS = 50;
    /** 分布式锁 TTL。 */
    private static final Duration LOCK_TTL = Duration.ofMinutes(10);

    private final PointsService pointsService;
    private final StringRedisTemplate stringRedisTemplate;

    @Scheduled(cron = "${yunyu.job.points-expire-cron:0 30 3 * * *}")
    public void run() {
        String lockKey = CommonConstants.LOCK_PREFIX + "job:points_expire";
        if (!Boolean.TRUE.equals(stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", LOCK_TTL))) {
            log.info("[JOB] 积分过期扫描：另一实例正在执行，跳过");
            return;
        }
        long start = System.currentTimeMillis();
        int total = 0;
        int rounds = 0;
        try {
            while (rounds++ < MAX_ROUNDS) {
                int done = pointsService.expireScan(BATCH);
                if (done <= 0) {
                    break;
                }
                total += done;
            }
        } catch (Exception e) {
            // 吞掉异常：抛出去只会让本次 cron 静默失败，下轮照跑，日志才是能追查的东西
            log.error("[JOB] 积分过期扫描异常，已处理 {} 条", total, e);
            return;
        } finally {
            stringRedisTemplate.delete(lockKey);
        }
        if (total > 0) {
            log.info("[JOB] 积分过期扫描完成：{} 条流水作废，耗时 {}ms", total, System.currentTimeMillis() - start);
        }
        if (rounds > MAX_ROUNDS) {
            log.warn("[JOB] 积分过期扫描达到轮次上限 {}，仍有积压待下轮处理", MAX_ROUNDS);
        }
    }
}
