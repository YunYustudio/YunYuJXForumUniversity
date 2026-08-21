package yunyu.jxforum.digital.job;

import java.time.Duration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.digital.push.client.PushProperties;
import yunyu.jxforum.digital.push.service.WecomPushService;

/**
 * 企微群推送轮询（设计文档 第七章，每 2 分钟一次，对齐桌面推送助手的 interval）。
 *
 * <p>只负责"按点触发"，谁该推、推几条全在 {@link WecomPushService#scanAndPush()} 里：
 * 群绑定水位线、{@code wecom_push_log} 去重、单轮 {@code scanBatchSize} 上限三道闸门都在 Service 层。
 *
 * <p>这里刻意<b>不</b>循环扫到底——推送是有节奏的动作，一轮只放 {@code scanBatchSize} 条，
 * 积压再多也慢慢放，比一次性把几十条帖子灌进群里体面。
 *
 * <p>{@code yunyu.push.wecom-scan-enabled=false} 可单独关掉轮询（例如桌面助手离线时），
 * 不影响后台手动补推。
 *
 * <p>使用 Redis 分布式锁防止多实例并发执行。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "yunyu.job.enabled", havingValue = "true", matchIfMissing = true)
public class WecomPushJob {

    /** 分布式锁 TTL。 */
    private static final Duration LOCK_TTL = Duration.ofMinutes(3);

    private final WecomPushService wecomPushService;
    private final PushProperties pushProperties;
    private final StringRedisTemplate stringRedisTemplate;

    @Scheduled(cron = "${yunyu.job.wecom-push-cron:0 */2 * * * *}")
    public void run() {
        if (!pushProperties.isWecomScanEnabled()) {
            return;
        }
        String lockKey = CommonConstants.LOCK_PREFIX + "job:wecom_push";
        if (!Boolean.TRUE.equals(stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", LOCK_TTL))) {
            return;
        }
        try {
            int sent = wecomPushService.scanAndPush();
            if (sent > 0) {
                log.info("[JOB] 企微推送轮询：本轮发出 {} 条", sent);
            }
        } catch (Exception e) {
            // core 抖动 / 桌面助手离线都会走到这里；帖子没被标记已推，下轮自然重试
            log.error("[JOB] 企微推送轮询异常", e);
        } finally {
            stringRedisTemplate.delete(lockKey);
        }
    }
}
