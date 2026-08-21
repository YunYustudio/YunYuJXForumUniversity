package yunyu.jxforum.core.payment.schedule;

import java.time.Duration;
import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.core.payment.constant.PaymentConstants;
import yunyu.jxforum.core.payment.entity.PaymentOrder;
import yunyu.jxforum.core.payment.entity.PaymentRefund;
import yunyu.jxforum.core.payment.entity.PaymentTransfer;
import yunyu.jxforum.core.payment.service.PaymentService;
import yunyu.jxforum.core.support.client.PaymentClient;

/**
 * 支付中心主动对账（兜底）：回调可能丢失/延迟，本任务用「微信查单」作为资金真相来源。
 *
 * <p>覆盖三类待对账单据：
 * <ul>
 *   <li>支付单：未终态 → 查微信支付状态，SUCCESS 推进已支付、CLOSED/REVOKED/PAYERROR 推进已关闭</li>
 *   <li>转账单：未终态 → 查微信 transfer-bills，按状态推进（含 WAIT_USER_CONFIRM 需用户确认）</li>
 *   <li>退款单：未终态 → 查微信退款状态，SUCCESS/CLOSED/ABNORMAL 推进</li>
 * </ul>
 *
 * <p>mock 模式不查微信，直接跳过（本地台账由 mock 自动成功补齐）。
 *
 * @author 蕴宇数字智创工作室
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentReconcileSchedule {

    private final PaymentService paymentService;
    private final PaymentClient paymentClient;
    private final StringRedisTemplate stringRedisTemplate;

    private static final long LOCK_TTL_SECONDS = 300L;

    /** 每 5 分钟对账一次。 */
    @Scheduled(cron = "0 */5 * * * *")
    public void reconcile() {
        if (!paymentClient.realMode()) {
            return; // mock：无需查微信
        }
        if (!tryLock("pay:reconcile")) {
            return;
        }
        try {
            reconcilePayments();
            reconcileTransfers();
            reconcileRefunds();
        } catch (Exception e) {
            log.error("[RECONCILE] 对账任务异常", e);
        } finally {
            unlock("pay:reconcile");
        }
    }

    private void reconcilePayments() {
        List<PaymentOrder> pending = paymentService.pendingPaymentOrders(System.currentTimeMillis());
        for (PaymentOrder order : pending) {
            try {
                PaymentClient.TradeQueryResult r = paymentClient.queryTrade(order.getOutTradeNo());
                if (r == null) {
                    // 微信侧无此单（含已关单）：主动关单，防止取消/超时后用户仍可付款
                    paymentService.closeTrade(order.getOutTradeNo());
                    continue;
                }
                if (r.paid()) {
                    paymentService.handlePaySuccess(order.getOutTradeNo(), r.transactionId());
                } else if (r.closed()) {
                    paymentService.handlePayClosed(order.getOutTradeNo());
                } else {
                    // 未支付且未关闭：主动关单（超时未支付）
                    paymentService.closeTrade(order.getOutTradeNo());
                }
            } catch (Exception e) {
                log.warn("[RECONCILE] 支付单查单失败 outTradeNo={} cause={}", order.getOutTradeNo(), e.getMessage());
            }
        }
    }

    private void reconcileTransfers() {
        List<PaymentTransfer> pending = paymentService.pendingTransfers();
        for (PaymentTransfer t : pending) {
            try {
                PaymentClient.TransferQueryResult r = paymentClient.queryTransfer(t.getOutBillNo());
                if (r == null) {
                    continue;
                }
                paymentService.handleTransferResult(t.getOutBillNo(), r.state(),
                        r.transferBillNo(), r.packageInfo(), r.failReason());
            } catch (Exception e) {
                log.warn("[RECONCILE] 转账单查单失败 outBillNo={} cause={}", t.getOutBillNo(), e.getMessage());
            }
        }
    }

    private void reconcileRefunds() {
        List<PaymentRefund> pending = paymentService.pendingRefunds();
        for (PaymentRefund r : pending) {
            try {
                PaymentClient.RefundQueryResult q = paymentClient.queryRefund(r.getOutRefundNo());
                if (q == null) {
                    continue;
                }
                paymentService.handleRefundResult(r.getOutRefundNo(), q.status());
            } catch (Exception e) {
                log.warn("[RECONCILE] 退款单查单失败 outRefundNo={} cause={}", r.getOutRefundNo(), e.getMessage());
            }
        }
    }

    private boolean tryLock(String task) {
        String key = CommonConstants.LOCK_PREFIX + task;
        return Boolean.TRUE.equals(stringRedisTemplate.opsForValue()
                .setIfAbsent(key, "1", Duration.ofSeconds(LOCK_TTL_SECONDS)));
    }

    private void unlock(String task) {
        stringRedisTemplate.delete(CommonConstants.LOCK_PREFIX + task);
    }
}
