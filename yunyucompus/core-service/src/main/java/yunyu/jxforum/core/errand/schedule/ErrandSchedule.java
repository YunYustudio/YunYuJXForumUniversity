package yunyu.jxforum.core.errand.schedule;

import java.time.Duration;
import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.core.errand.entity.ErrandOrder;
import yunyu.jxforum.core.errand.mapper.ErrandOrderMapper;
import yunyu.jxforum.core.errand.service.ErrandOrderService;
import yunyu.jxforum.core.support.constant.CoreConstants;

/**
 * 跑腿定时任务（设计文档 第五章）。
 *
 * <p><b>订单超时扫描</b>（每分钟）：
 * <ul>
 *   <li>{@code waiting_runner} 超过 {@code deadline_at} → 自动取消 + 退款</li>
 *   <li>{@code pending_payment} 超过 30 分钟 → 自动取消（未支付无退款）</li>
 *   <li>{@code waiting_confirm} 超过 48 小时 → 系统自动确认 + 转账</li>
 * </ul>
 *
 * <p><b>资金链路重试</b>（每 10 分钟）：
 * <ul>
 *   <li>{@code transfer_status=FAILED} 且 {@code status=transfer_processing} → 重试转账</li>
 *   <li>{@code refund_status=ABNORMAL} → 重试退款</li>
 * </ul>
 *
 * <p>通过 {@link ErrandOrderService#adminCancel} 逐单处理超时取消，确保 PaymentClient 退款链路完整执行。
 * 所有定时任务使用 Redis 分布式锁，防止多实例并发执行。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ErrandSchedule {

    private final ErrandOrderMapper orderMapper;
    private final ErrandOrderService errandOrderService;
    private final StringRedisTemplate stringRedisTemplate;

    /** 分布式锁 TTL（秒）。 */
    private static final long LOCK_TTL_SECONDS = 120L;

    /**
     * 超时扫描：每分钟执行。
     * 覆盖三种超时场景：未接单超时、未支付超时、未确认超时。
     */
    @Scheduled(cron = "0 * * * * *")
    public void scanTimeoutOrders() {
        if (!tryAcquireLock("errand:scan_timeout")) {
            return;
        }
        try {
            scanWaitingRunnerTimeout();
            scanPendingPaymentTimeout();
            scanWaitingConfirmTimeout();
        } finally {
            releaseLock("errand:scan_timeout");
        }
    }

    /**
     * 转账重试：每 10 分钟执行。
     * 对 transfer_status=FAILED 且 status=transfer_processing 的订单重新发起转账。
     */
    @Scheduled(cron = "0 */10 * * * *")
    public void retryFailedTransfers() {
        if (!tryAcquireLock("errand:retry_transfer")) {
            return;
        }
        try {
            int count = errandOrderService.retryFailedTransfers();
            if (count > 0) {
                log.info("[SCHEDULE] 转账重试成功 {} 条", count);
            }
        } catch (Exception e) {
            log.error("[SCHEDULE] 转账重试任务异常", e);
        } finally {
            releaseLock("errand:retry_transfer");
        }
    }

    /**
     * 退款重试：每 10 分钟执行。
     * 对 refund_status=ABNORMAL 的订单重新发起退款。
     */
    @Scheduled(cron = "0 */10 * * * *")
    public void retryAbnormalRefunds() {
        if (!tryAcquireLock("errand:retry_refund")) {
            return;
        }
        try {
            int count = errandOrderService.retryAbnormalRefunds();
            if (count > 0) {
                log.info("[SCHEDULE] 退款重试成功 {} 条", count);
            }
        } catch (Exception e) {
            log.error("[SCHEDULE] 退款重试任务异常", e);
        } finally {
            releaseLock("errand:retry_refund");
        }
    }

    /** 每分钟补偿支付成功与业务取消并发产生的资金不一致。 */
    @Scheduled(cron = "20 * * * * *")
    public void reconcileCancelledPaidOrders() {
        if (!tryAcquireLock("errand:cancelled_paid_refund")) {
            return;
        }
        try {
            int count = errandOrderService.reconcileCancelledPaidOrders();
            if (count > 0) {
                log.warn("[SCHEDULE] 已取消但支付成功订单自动退款处理 {} 条", count);
            }
        } catch (Exception e) {
            log.error("[SCHEDULE] 已取消支付成功退款补偿任务异常", e);
        } finally {
            releaseLock("errand:cancelled_paid_refund");
        }
    }

    /* ================================================================ 内部方法 */

    /** 扫描待接单超时：deadline_at < now AND status=waiting_runner → 自动取消 + 退款。 */
    private void scanWaitingRunnerTimeout() {
        List<ErrandOrder> timeoutOrders = orderMapper.selectList(
                Wrappers.<ErrandOrder>lambdaQuery()
                        .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_WAITING_RUNNER)
                        .isNotNull(ErrandOrder::getDeadlineAt)
                        .lt(ErrandOrder::getDeadlineAt, System.currentTimeMillis()));
        if (timeoutOrders.isEmpty()) {
            return;
        }
        int cancelled = 0;
        for (ErrandOrder order : timeoutOrders) {
            try {
                errandOrderService.adminCancel(0L, order.getId(), "超时未接单，系统自动取消");
                cancelled++;
            } catch (Exception e) {
                log.warn("[SCHEDULE] 超时取消失败 orderId={} cause={}", order.getId(), e.getMessage());
            }
        }
        if (cancelled > 0) {
            log.info("[SCHEDULE] 超时未接单自动取消+退款 {} 条", cancelled);
        }
    }

    /** 扫描待支付超时：created_at < now-30min AND status=pending_payment → 自动取消（未支付无退款）。 */
    private void scanPendingPaymentTimeout() {
        long cutoff = System.currentTimeMillis() - CoreConstants.PAYMENT_TIMEOUT_MILLIS;
        List<ErrandOrder> unpaidOrders = orderMapper.selectList(
                Wrappers.<ErrandOrder>lambdaQuery()
                        .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_PENDING_PAYMENT)
                        .lt(ErrandOrder::getCreatedAt, cutoff));
        if (unpaidOrders.isEmpty()) {
            return;
        }
        int cancelled = 0;
        for (ErrandOrder order : unpaidOrders) {
            try {
                errandOrderService.adminCancel(0L, order.getId(), "超时未支付，系统自动取消");
                cancelled++;
            } catch (Exception e) {
                log.warn("[SCHEDULE] 超时未支付取消失败 orderId={} cause={}", order.getId(), e.getMessage());
            }
        }
        if (cancelled > 0) {
            log.info("[SCHEDULE] 超时未支付自动取消 {} 条", cancelled);
        }
    }

    /** 扫描待确认超时：delivered_at < now-48h AND status=waiting_confirm → 系统自动确认 + 转账。 */
    private void scanWaitingConfirmTimeout() {
        long cutoff = System.currentTimeMillis() - CoreConstants.CONFIRM_TIMEOUT_MILLIS;
        List<ErrandOrder> confirmTimeoutOrders = orderMapper.selectList(
                Wrappers.<ErrandOrder>lambdaQuery()
                        .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_WAITING_CONFIRM)
                        .isNotNull(ErrandOrder::getDeliveredAt)
                        .lt(ErrandOrder::getDeliveredAt, cutoff));
        if (confirmTimeoutOrders.isEmpty()) {
            return;
        }
        int confirmed = 0;
        for (ErrandOrder order : confirmTimeoutOrders) {
            try {
                errandOrderService.systemAutoConfirm(order.getId());
                confirmed++;
            } catch (Exception e) {
                log.warn("[SCHEDULE] 超时自动确认失败 orderId={} cause={}", order.getId(), e.getMessage());
            }
        }
        if (confirmed > 0) {
            log.info("[SCHEDULE] 超时未确认自动确认+转账 {} 条", confirmed);
        }
    }

    /** 尝试获取 Redis 分布式锁，防止多实例并发执行同一任务。 */
    private boolean tryAcquireLock(String taskName) {
        String lockKey = CommonConstants.LOCK_PREFIX + taskName;
        return Boolean.TRUE.equals(stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", Duration.ofSeconds(LOCK_TTL_SECONDS)));
    }

    /** 释放分布式锁。 */
    private void releaseLock(String taskName) {
        String lockKey = CommonConstants.LOCK_PREFIX + taskName;
        stringRedisTemplate.delete(lockKey);
    }
}
