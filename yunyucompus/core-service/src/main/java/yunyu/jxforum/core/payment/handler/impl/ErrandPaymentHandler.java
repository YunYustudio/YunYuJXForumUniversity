package yunyu.jxforum.core.payment.handler.impl;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.core.errand.service.ErrandOrderService;
import yunyu.jxforum.core.payment.constant.PaymentConstants;
import yunyu.jxforum.core.payment.entity.PaymentOrder;
import yunyu.jxforum.core.payment.entity.PaymentRefund;
import yunyu.jxforum.core.payment.entity.PaymentTransfer;
import yunyu.jxforum.core.payment.handler.PaymentBizHandler;

/**
 * 跑腿业务支付事件处理器（实现 {@link PaymentBizHandler}）。
 *
 * <p>支付中心在<b>同一事务</b>内回调本处理器，把"资金台账状态"转换为"跑腿订单状态"：
 * <ul>
 *   <li>{@code onPaySuccess}      → pending_payment → waiting_runner</li>
 *   <li>{@code onPayClosed}       → 释放（本地跑腿订单暂不持有库存，故仅留痕告警）</li>
 *   <li>{@code onTransferSuccess} → transfer_processing → completed（钱已到跑腿员零钱）</li>
 *   <li>{@code onTransferFailed}  → transfer_status=failed，停留 transfer_processing 待重试</li>
 *   <li>{@code onRefundSuccess}   → refund_status=success</li>
 *   <li>{@code onRefundFailed}    → refund_status=abnormal，待人工/重试</li>
 * </ul>
 *
 * <p>注意：转账处于 {@code WAIT_USER_CONFIRM} 时<b>不在此处</b>推进订单——前端需拿 package_info
 * 调 {@code wx.requestMerchantTransfer} 拉起确认收款，确认后由微信回调/对账驱动 {@code onTransferSuccess}。
 *
 * <p>依赖 {@link ErrandOrderService} 用 {@link Lazy} 延迟注入，打破
 * 「支付中心 → 本处理器 → 跑腿服务 → 支付中心」的构造期循环依赖。
 *
 * @author 蕴宇数字智创工作室
 */
@Slf4j
@Component
public class ErrandPaymentHandler implements PaymentBizHandler {

    private final ErrandOrderService errandOrderService;

    /**
     * 构造参数直接标注 @Lazy，确保 Spring 读取到延迟注入（不依赖 Lombok 把字段 @Lazy 复制到构造参数，
     * 本仓库已实测该复制不稳定），打破「支付中心 → 本处理器 → 跑腿服务 → 支付中心」的构造期循环依赖。
     */
    @Lazy
    public ErrandPaymentHandler(@Lazy ErrandOrderService errandOrderService) {
        this.errandOrderService = errandOrderService;
    }

    @Override
    public String businessType() {
        return PaymentConstants.BIZ_ERRAND;
    }

    @Override
    public void onPaySuccess(PaymentOrder order) {
        errandOrderService.confirmPay(order);
    }

    @Override
    public void onPayClosed(PaymentOrder order) {
        // 跑腿订单无预留库存，关闭即结束；仅记录资金台账已关闭
        log.info("[ERRAND-PAY] 支付关闭（未支付），业务订单停留待支付 bizId={}", order.getBusinessId());
    }

    @Override
    public void onTransferSuccess(PaymentTransfer transfer) {
        errandOrderService.confirmTransfer(transfer);
    }

    @Override
    public void onTransferFailed(PaymentTransfer transfer) {
        errandOrderService.confirmTransferFail(transfer);
    }

    @Override
    public void onRefundSuccess(PaymentRefund refund) {
        errandOrderService.confirmRefund(refund);
    }

    @Override
    public void onRefundFailed(PaymentRefund refund) {
        errandOrderService.confirmRefundFail(refund);
    }
}
