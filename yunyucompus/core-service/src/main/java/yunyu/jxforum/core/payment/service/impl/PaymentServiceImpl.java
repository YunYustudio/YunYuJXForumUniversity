package yunyu.jxforum.core.payment.service.impl;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.payment.constant.PaymentConstants;
import yunyu.jxforum.core.payment.entity.PaymentOrder;
import yunyu.jxforum.core.payment.entity.PaymentRefund;
import yunyu.jxforum.core.payment.entity.PaymentTransfer;
import yunyu.jxforum.core.payment.service.PaymentService;
import yunyu.jxforum.core.payment.support.OrderNoGenerator;
import yunyu.jxforum.core.support.client.PaymentClient;
import yunyu.jxforum.core.support.client.WxPayProperties;

/**
 * 支付中心实现（统一支付编排器）。
 *
 * <p>本类<b>不持有任何外部调用的事务边界</b>：下单/退款/转账发起是「写台账 → 调微信」两步，
 * 任一步失败都让台账保持可排查状态；真正的"状态推进 + 业务分发"落在 {@link PaymentStateMachine} 的事务里。
 *
 * <p>mock 模式（dev 默认）下提供「自动成功」能力：本地无需微信商户号即可跑通完整业务闭环；
 * 想验证前端确认收款 / 退款回调路径时，可关掉对应 auto 开关观察 WAIT_USER_CONFIRM 中间态。
 *
 * @author 蕴宇数字智创工作室
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentStateMachine stateMachine;
    private final PaymentClient paymentClient;
    private final WxPayProperties wxPayProperties;
    private final OrderNoGenerator orderNoGenerator;

    /* ===================== 支付 ===================== */

    @Override
    public PrepayVO createPayment(CreatePaymentCommand command) {
        PaymentStateMachine.checkAmount(command.amountFen());
        if (command.payerOpenid() == null || command.payerOpenid().isBlank()) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "支付者 openid 不能为空");
        }
        // 幂等：同业务未支付单复用 out_trade_no；已支付则拒绝重复支付
        PaymentOrder existed = stateMachine.findPaymentByBusiness(command.businessType(), command.businessId());
        if (existed != null) {
            if (PaymentConstants.PAY_STATUS_PAID.equals(existed.getStatus())
                    || PaymentConstants.PAY_STATUS_REFUNDED.equals(existed.getStatus())
                    || PaymentConstants.PAY_STATUS_REFUNDING.equals(existed.getStatus())) {
                throw new BizException(ResultCode.TRADE_PAY_REPEATED);
            }
            if (existed.getAmountFen() != null && !existed.getAmountFen().equals(command.amountFen())) {
                throw new BizException(ResultCode.TRADE_PAY_REPEATED, "金额与已存在支付单不一致");
            }
            // 复用未支付单重新下单
            return doPrepay(existed);
        }
        // 新建支付单
        PaymentOrder order = new PaymentOrder();
        order.setPaymentNo(orderNoGenerator.paymentNo());
        order.setOutTradeNo(orderNoGenerator.outTradeNo(prefixOf(command.businessType())));
        order.setBusinessType(command.businessType());
        order.setBusinessId(command.businessId());
        order.setPayerUserId(command.payerUserId());
        order.setPayerOpenid(command.payerOpenid());
        order.setChannel(PaymentConstants.CHANNEL_WECHAT);
        order.setAmountFen(command.amountFen());
        order.setCurrency("CNY");
        order.setDescription(command.description());
        order.setAttach(command.businessType() + ":" + command.businessId());
        order.setStatus(PaymentConstants.PAY_STATUS_CREATED);
        order.setExpireAt(System.currentTimeMillis() + (long) wxPayProperties.getPayExpireMinutes() * 60_000L);
        stateMachine.insertPayment(order);
        return doPrepay(order);
    }

    private PrepayVO doPrepay(PaymentOrder order) {
        String outTradeNo = order.getOutTradeNo();
        try {
            PaymentClient.PrepayResult r = paymentClient.prepay(new PaymentClient.PrepayCommand(
                    outTradeNo, order.getAmountFen(), order.getPayerOpenid(),
                    order.getDescription(), order.getAttach(), order.getExpireAt()));
            // 标记 paying
            stateMachine.markPaying(outTradeNo);
            // mock 自动成功：本地可跑通完整闭环（生产由微信回调驱动，不会走这里）
            if (!paymentClient.realMode() && wxPayProperties.isMockPayAutoSuccess()) {
                log.info("[PAY] mock 自动确认支付 outTradeNo={}", outTradeNo);
                CompletableFuture.runAsync(() -> handlePaySuccess(outTradeNo, outTradeNo))
                        .exceptionally(ex -> {
                            log.error("[PAY] mock 支付异步落地失败 outTradeNo={}", outTradeNo, ex);
                            return null;
                        });
            }
            return new PrepayVO(order.getPaymentNo(), outTradeNo, order.getAmountFen(),
                    r.prepayId(), r.appId(), r.timeStamp(), r.nonceStr(),
                    r.packageVal(), r.signType(), r.paySign());
        } catch (Exception e) {
            stateMachine.markError(outTradeNo, safeMsg(e));
            throw e instanceof BizException ? (BizException) e
                    : new BizException(ResultCode.TRADE_PAY_FAILED, safeMsg(e));
        }
    }

    @Override
    public void handlePaySuccess(String outTradeNo, String transactionId) {
        PaymentOrder order = stateMachine.findPaymentByOutTradeNo(outTradeNo);
        if (order == null) {
            log.error("[PAY] 支付成功回调但台账缺失 outTradeNo={}", outTradeNo);
            return;
        }
        String txn = transactionId != null ? transactionId
                : (order.getTransactionId() != null ? order.getTransactionId() : outTradeNo);
        stateMachine.markPaid(outTradeNo, txn);
    }

    @Override
    public void handlePayClosed(String outTradeNo) {
        stateMachine.markClosed(outTradeNo);
    }

    @Override
    public void closeTrade(String outTradeNo) {
        paymentClient.closeTrade(outTradeNo);
        stateMachine.markClosed(outTradeNo);
    }

    /* ===================== 退款 ===================== */

    @Override
    public PaymentRefund refund(RefundCommand command) {
        PaymentStateMachine.checkAmount(command.refundFen());
        PaymentOrder order = stateMachine.findPaymentByOutTradeNo(command.outTradeNo());
        if (order == null) {
            throw new BizException(ResultCode.TRADE_ORDER_NOT_FOUND, "退款：支付单不存在");
        }
        if (!PaymentConstants.PAY_STATUS_PAID.equals(order.getStatus())
                && !PaymentConstants.PAY_STATUS_REFUNDING.equals(order.getStatus())) {
            throw new BizException(ResultCode.TRADE_REFUND_FAILED, "订单当前状态不可退款");
        }
        int unrefunded = (order.getAmountFen() == null ? 0 : order.getAmountFen())
                - (order.getRefundedFen() == null ? 0 : order.getRefundedFen());
        if (command.refundFen() > unrefunded) {
            throw new BizException(ResultCode.TRADE_REFUND_FAILED, "退款金额超过可退余额");
        }
        // 幂等复用：同业务 + 同金额 + 同原支付单，已有 processing 退款单则直接复用，不再发新 outRefundNo
        PaymentRefund existing = stateMachine.findProcessingRefund(command.businessType(), command.businessId(),
                command.refundFen(), command.outTradeNo());
        if (existing != null) {
            log.info("[PAY] 退款幂等复用已有 processing 单 outRefundNo={} biz={} bizId={}",
                    existing.getOutRefundNo(), command.businessType(), command.businessId());
            return existing;
        }
        // 原子预留（超额 → reserveRefund 返回 false → 抛异常）
        if (!stateMachine.reserveRefund(command.outTradeNo(), command.refundFen())) {
            throw new BizException(ResultCode.TRADE_REFUND_FAILED, "退款金额超过可退余额或订单状态不可退款");
        }
        String outRefundNo = orderNoGenerator.outRefundNo(prefixOf(command.businessType()));
        PaymentRefund refund = new PaymentRefund();
        refund.setRefundNo(orderNoGenerator.refundNo());
        refund.setPaymentOrderId(order.getId());
        refund.setOutTradeNo(command.outTradeNo());
        refund.setOutRefundNo(outRefundNo);
        refund.setBusinessType(command.businessType());
        refund.setBusinessId(command.businessId());
        refund.setUserId(order.getPayerUserId());
        refund.setTotalFen(order.getAmountFen());
        refund.setRefundFen(command.refundFen());
        refund.setReason(command.reason());
        refund.setStatus(PaymentConstants.REFUND_STATUS_PROCESSING);
        stateMachine.insertRefund(refund);

        try {
            PaymentClient.RefundResult r = refundWithRetry(command, outRefundNo, order.getAmountFen());
            if (r.success()) {
                // 同步成功：直接落地
                stateMachine.applyRefundResult(refund, "SUCCESS");
            }
            // mock 自动成功：异步补齐落地（与支付一致，纯本地便利）
            if (!paymentClient.realMode() && wxPayProperties.isMockRefundAutoSuccess()) {
                CompletableFuture.runAsync(() -> handleRefundResult(outRefundNo))
                        .exceptionally(ex -> {
                            log.error("[PAY] mock 退款异步落地失败 outRefundNo={}", outRefundNo, ex);
                            return null;
                        });
            }
        } catch (Exception e) {
            // 退款发起失败：释放预留 + 标记异常，避免额度被占用
            stateMachine.releaseRefund(command.outTradeNo(), command.refundFen(), false);
            refund.setStatus(PaymentConstants.REFUND_STATUS_ABNORMAL);
            refund.setFailReason(safeMsg(e));
            stateMachine.updateRefund(refund);
            throw e instanceof BizException ? (BizException) e
                    : new BizException(ResultCode.TRADE_REFUND_FAILED, safeMsg(e));
        }
        return refund;
    }

    @Override
    public void handleRefundResult(String outRefundNo) {
        PaymentRefund refund = stateMachine.findRefundByOutRefundNo(outRefundNo);
        if (refund == null) {
            log.error("[PAY] 退款回调但台账缺失 outRefundNo={}", outRefundNo);
            return;
        }
        PaymentOrder order = stateMachine.findPaymentByOutTradeNo(refund.getOutTradeNo());
        if (order == null) {
            log.error("[PAY] 退款回调但支付单缺失 outRefundNo={} outTradeNo={}", outRefundNo, refund.getOutTradeNo());
            return;
        }
        // 回调路径：沿用台账现有状态重新落地（保持幂等）
        stateMachine.applyRefundResult(refund, refund.getStatus());
    }

    /** 对账路径：用<b>微信查单真实结果</b>推进退款状态。 */
    @Override
    public void handleRefundResult(String outRefundNo, String wxStatus) {
        PaymentRefund refund = stateMachine.findRefundByOutRefundNo(outRefundNo);
        if (refund == null) {
            log.error("[PAY] 退款对账但台账缺失 outRefundNo={}", outRefundNo);
            return;
        }
        stateMachine.applyRefundResult(refund, wxStatus);
    }

    /* ===================== 转账 ===================== */

    @Override
    public PaymentTransfer createTransfer(CreateTransferCommand command) {
        PaymentStateMachine.checkAmount(command.amountFen());
        if (command.payeeOpenid() == null || command.payeeOpenid().isBlank()) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "收款人 openid 不能为空");
        }
        String outBillNo = orderNoGenerator.outBillNo(prefixOf(command.businessType()));
        PaymentTransfer transfer = new PaymentTransfer();
        transfer.setTransferNo(orderNoGenerator.transferNo());
        transfer.setOutBillNo(outBillNo);
        transfer.setBusinessType(command.businessType());
        transfer.setBusinessId(command.businessId());
        transfer.setPayerUserId(command.payerUserId());
        transfer.setPayeeUserId(command.payeeUserId());
        transfer.setPayeeOpenid(command.payeeOpenid());
        transfer.setAmountFen(command.amountFen());
        transfer.setRemark(command.remark());
        transfer.setSceneId(wxPayProperties.getTransferSceneId());
        transfer.setStatus(PaymentConstants.TRANSFER_STATUS_ACCEPTED);
        stateMachine.insertTransfer(transfer);

        try {
            PaymentClient.TransferResult r = paymentClient.transfer(new PaymentClient.TransferCommand(
                    outBillNo, command.amountFen(), command.payeeOpenid(), command.userName(), command.remark()));
            stateMachine.applyTransferResult(transfer, r.state(), r.transferBillNo(), r.packageInfo(), null);
            // mock 自动成功：异步补齐成功落地（直接以 4 参重载推进到 SUCCESS，dev 闭环才跑得通）
            if (!paymentClient.realMode() && wxPayProperties.isMockTransferAutoSuccess()) {
                CompletableFuture.runAsync(() -> handleTransferResult(outBillNo,
                                PaymentConstants.TRANSFER_STATUS_SUCCESS, null, null, null))
                        .exceptionally(ex -> {
                            log.error("[PAY] mock 转账异步落地失败 outBillNo={}", outBillNo, ex);
                            return null;
                        });
            }
            return stateMachine.findTransferByOutBillNo(outBillNo);
        } catch (Exception e) {
            stateMachine.applyTransferResult(transfer, PaymentConstants.TRANSFER_STATUS_FAILED,
                    null, null, safeMsg(e));
            throw e instanceof BizException ? (BizException) e
                    : new BizException(ResultCode.TRADE_TRANSFER_FAILED, safeMsg(e));
        }
    }

    @Override
    public void handleTransferResult(String outBillNo) {
        PaymentTransfer transfer = stateMachine.findTransferByOutBillNo(outBillNo);
        if (transfer == null) {
            log.error("[PAY] 转账回调但台账缺失 outBillNo={}", outBillNo);
            return;
        }
        // 回调路径：未带真实查询结果，按台账现有状态重新落地（保持幂等）
        stateMachine.applyTransferResult(transfer, transfer.getStatus(),
                transfer.getTransferBillNo(), transfer.getPackageInfo(), transfer.getFailReason());
    }

    /** 对账路径：用<b>微信查单真实结果</b>推进状态（回调丢失时的兜底真相来源）。 */
    public void handleTransferResult(String outBillNo, String wxState,
                                      String transferBillNo, String packageInfo, String failReason) {
        PaymentTransfer transfer = stateMachine.findTransferByOutBillNo(outBillNo);
        if (transfer == null) {
            log.error("[PAY] 转账对账但台账缺失 outBillNo={}", outBillNo);
            return;
        }
        stateMachine.applyTransferResult(transfer, wxState, transferBillNo, packageInfo, failReason);
    }

    /* ===================== 查询 ===================== */

    @Override
    public PaymentOrder getPaymentByOutTradeNo(String outTradeNo) {
        return stateMachine.findPaymentByOutTradeNo(outTradeNo);
    }

    @Override
    public PaymentOrder getPaymentByBusiness(String businessType, Long businessId) {
        return stateMachine.findPaymentByBusiness(businessType, businessId);
    }

    @Override
    public PaymentRefund getRefundByOutRefundNo(String outRefundNo) {
        return stateMachine.findRefundByOutRefundNo(outRefundNo);
    }

    @Override
    public PaymentRefund getLatestRefund(String businessType, Long businessId, String outTradeNo) {
        return stateMachine.findLatestRefund(businessType, businessId, outTradeNo);
    }

    @Override
    public PaymentTransfer getTransferByOutBillNo(String outBillNo) {
        return stateMachine.findTransferByOutBillNo(outBillNo);
    }

    @Override
    public List<PaymentOrder> pendingPaymentOrders(long now) {
        return stateMachine.pendingPaymentOrders(now);
    }

    @Override
    public List<PaymentTransfer> pendingTransfers() {
        return stateMachine.pendingTransfers();
    }

    @Override
    public List<PaymentRefund> pendingRefunds() {
        return stateMachine.pendingRefunds();
    }

    @Override
    public PaymentOrder syncPayment(String outTradeNo) {
        PaymentOrder order = stateMachine.findPaymentByOutTradeNo(outTradeNo);
        if (order == null) {
            return null;
        }
        // 未终态且真实模式：用微信查单结果推进（回调可能慢/丢，这里兜底）
        if (paymentClient.realMode()
                && !PaymentConstants.PAY_STATUS_PAID.equals(order.getStatus())
                && !PaymentConstants.PAY_STATUS_CLOSED.equals(order.getStatus())
                && !PaymentConstants.PAY_STATUS_REFUNDED.equals(order.getStatus())) {
            try {
                PaymentClient.TradeQueryResult r = paymentClient.queryTrade(outTradeNo);
                if (r != null) {
                    if (r.paid()) {
                        handlePaySuccess(outTradeNo, r.transactionId());
                    } else if (r.closed()) {
                        handlePayClosed(outTradeNo);
                    }
                }
            } catch (Exception e) {
                log.warn("[PAY] syncPayment 查单失败 outTradeNo={} cause={}", outTradeNo, e.getMessage());
            }
        }
        return stateMachine.findPaymentByOutTradeNo(outTradeNo);
    }

    @Override
    public PaymentTransfer syncTransfer(String outBillNo) {
        PaymentTransfer transfer = stateMachine.findTransferByOutBillNo(outBillNo);
        if (transfer == null) {
            return null;
        }
        // 未终态且真实模式：用微信查单真实结果推进（回调丢失/重试任务兜底的真相来源）
        if (paymentClient.realMode()
                && !PaymentConstants.TRANSFER_STATUS_SUCCESS.equals(transfer.getStatus())
                && !PaymentConstants.TRANSFER_STATUS_FAILED.equals(transfer.getStatus())
                && !PaymentConstants.TRANSFER_STATUS_CANCELLED.equals(transfer.getStatus())) {
            try {
                PaymentClient.TransferQueryResult r = paymentClient.queryTransfer(outBillNo);
                if (r != null) {
                    handleTransferResult(outBillNo, r.state(), r.transferBillNo(), r.packageInfo(), r.failReason());
                }
            } catch (Exception e) {
                log.warn("[PAY] syncTransfer 查单失败 outBillNo={} cause={}", outBillNo, e.getMessage());
            }
        }
        return stateMachine.findTransferByOutBillNo(outBillNo);
    }

    @Override
    public PaymentRefund syncRefund(String outRefundNo) {
        PaymentRefund refund = stateMachine.findRefundByOutRefundNo(outRefundNo);
        if (refund == null) {
            return null;
        }
        // 未终态且真实模式：用微信查单真实结果推进（回调丢失/重试任务兜底的真相来源）
        if (paymentClient.realMode()
                && !PaymentConstants.REFUND_STATUS_SUCCESS.equals(refund.getStatus())
                && !PaymentConstants.REFUND_STATUS_CLOSED.equals(refund.getStatus())
                && !PaymentConstants.REFUND_STATUS_ABNORMAL.equals(refund.getStatus())) {
            try {
                PaymentClient.RefundQueryResult q = paymentClient.queryRefund(outRefundNo);
                if (q != null) {
                    handleRefundResult(outRefundNo, q.status());
                }
            } catch (Exception e) {
                log.warn("[PAY] syncRefund 查单失败 outRefundNo={} cause={}", outRefundNo, e.getMessage());
            }
        }
        return stateMachine.findRefundByOutRefundNo(outRefundNo);
    }

    @Override
    public PaymentTransfer latestTransfer(String businessType, Long businessId) {
        return stateMachine.latestTransfer(businessType, businessId);
    }

    /* ===================== 内部工具 ===================== */

    private static String prefixOf(String businessType) {
        return switch (businessType) {
            case PaymentConstants.BIZ_ERRAND -> "err";
            case PaymentConstants.BIZ_MEMBER -> "mem";
            case PaymentConstants.BIZ_RECHARGE -> "rcg";
            case PaymentConstants.BIZ_MALL -> "mall";
            default -> "pay";
        };
    }

    private static String safeMsg(Exception e) {
        String m = e.getMessage();
        return m != null && m.length() > 500 ? m.substring(0, 500) : m;
    }

    /**
     * 退款发起：对网络类（非业务）异常做有限次退避重试。
     * <p>业务异常（{@link BizException}）不重试，直接抛出由上层转为标准错误码；
     * 网络/超时等可重试异常最多重试 3 次，每次间隔 500ms。
     */
    private PaymentClient.RefundResult refundWithRetry(PaymentService.RefundCommand command,
                                                       String outRefundNo, int totalFen) {
        final int maxAttempts = 3;
        final long backoffMillis = 500;
        Exception last = null;
        for (int attempt = 0; attempt < maxAttempts; attempt++) {
            try {
                return paymentClient.refund(new PaymentClient.RefundCommand(
                        command.outTradeNo(), outRefundNo, command.refundFen(), totalFen, command.reason()));
            } catch (BizException be) {
                throw be; // 业务失败（余额/参数等）不重试
            } catch (Exception e) {
                last = e;
                log.warn("[PAY] 退款发起第{}次失败，{}ms 后重试 outRefundNo={} cause={}",
                        attempt + 1, backoffMillis, outRefundNo, e.getMessage());
                if (attempt < maxAttempts - 1) {
                    try {
                        Thread.sleep(backoffMillis);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        throw last instanceof RuntimeException re ? re
                : new BizException(ResultCode.TRADE_REFUND_FAILED, safeMsg(last));
    }
}
