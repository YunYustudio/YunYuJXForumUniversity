package yunyu.jxforum.digital.job;

import java.time.Duration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.digital.activity.service.ActivityService;

/**
 * 活动状态推进（设计文档 第七章，每小时一次）。
 *
 * <p>draft → published → ongoing → ended，规则见 {@link ActivityService#advanceStatus()}。
 * {@code cancelled} 是运营的人工终态，机器不碰。
 *
 * <p>每小时一次意味着状态最多滞后一小时。用户端列表查询按 {@code status in (published, ongoing)} 过滤，
 * 报名接口另有 {@code start/end_time} 的实时校验兜底，所以滞后只影响展示分组，不会让人报上已结束的活动。
 *
 * <p>使用 Redis 分布式锁防止多实例并发执行。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "yunyu.job.enabled", havingValue = "true", matchIfMissing = true)
public class ActivityStatusJob {

    /** 分布式锁 TTL。 */
    private static final Duration LOCK_TTL = Duration.ofMinutes(5);

    private final ActivityService activityService;
    private final StringRedisTemplate stringRedisTemplate;

    @Scheduled(cron = "${yunyu.job.activity-status-cron:0 10 * * * *}")
    public void run() {
        String lockKey = CommonConstants.LOCK_PREFIX + "job:activity_status";
        if (!Boolean.TRUE.equals(stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", LOCK_TTL))) {
            log.info("[JOB] 活动状态推进：另一实例正在执行，跳过");
            return;
        }
        try {
            int changed = activityService.advanceStatus();
            if (changed > 0) {
                log.info("[JOB] 活动状态推进：{} 条变更", changed);
            }
        } catch (Exception e) {
            log.error("[JOB] 活动状态推进异常", e);
        } finally {
            stringRedisTemplate.delete(lockKey);
        }
    }
}
