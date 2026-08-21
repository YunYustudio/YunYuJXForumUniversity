package yunyu.jxforum.core.payment.service.impl;

import java.util.List;

import org.springframework.context.annotation.Lazy;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.payment.constant.PaymentConstants;
import yunyu.jxforum.core.payment.entity.PaymentOrder;
import yunyu.jxforum.core.payment.entity.PaymentRefund;
import yunyu.jxforum.core.payment.entity.PaymentTransfer;
import yunyu.jxforum.core.payment.handler.PaymentBizHandler;
import yunyu.jxforum.core.payment.handler.PaymentBizRegistry;
import yunyu.jxforum.core.payment.mapper.PaymentOrderMapper;
import yunyu.jxforum.core.payment.mapper.PaymentRefundMapper;
import yunyu.jxforum.core.payment.mapper.PaymentTransferMapper;
import yunyu.jxforum.core.support.constant.CoreConstants;

/**
 * 支付中心状态机：所有「资金台账状态推进 + 业务事件分发」的<b>唯一事务边界</b>。
 *
 * <p>设计要点：
 * <ul>
 *   <li>本类是支付中心的"真相写入点"，所有状态变更都在这里、且都在事务内；</li>
 *   <li>业务事件（{@link PaymentBizHandler}）在<b>同一事务</b>内被调用：台账与业务要么一起成功、要么一起回滚；</li>
 *   <li>每个落库动作都用<b>条件更新</b>（{@code where status = 期望旧值}）实现幂等，微信重投不会重复分发；</li>
 *   <li>退款金额用"原子预留 + 失败释放"杜绝超额退款（超额时条件更新 0 行 → 抛异常）。</li>
 * </ul>
 *
 * @author 蕴宇数字智创工作室
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentStateMachine {

    private final PaymentOrderMapper paymentOrderMapper;
    private final PaymentRefundMapper paymentRefundMapper;
    private final PaymentTransferMapper paymentTransferMapper;
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 注册表用 {@link Lazy} 延迟解析，避免「支付中心 → 业务处理器 → 业务服务 → 支付中心」的构造期循环依赖
     * （Spring Boot 2.6+ 默认禁止构造期循环依赖）。
     */
    @Lazy
    private final PaymentBizRegistry bizRegistry;

    /* ===================== 支付状态机 ===================== */

    /**
     * 支付成功落地（幂等）。返回是否首次真正推进（首次推进才会分发业务事件）。
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean markPaid(String outTradeNo, String transactionId) {
        PaymentOrder order = paymentOrderMapper.selectOne(
                Wrappers.<PaymentOrder>lambdaQuery().eq(PaymentOrder::getOutTradeNo, outTradeNo));
        if (order == null) {
            log.error("[PAY-SM] 支付成功但台账不存在 outTradeNo={}", outTradeNo);
            return false;
        }
        if (PaymentConstants.PAY_STATUS_PAID.equals(order.getStatus())
                || PaymentConstants.PAY_STATUS_REFUNDED.equals(order.getStatus())
                || PaymentConstants.PAY_STATUS_REFUNDING.equals(order.getStatus())) {
            return false; // 已是终态/退款中，幂等跳过
        }
        int rows = paymentOrderMapper.update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .eq(PaymentOrder::getId, order.getId())
                .in(PaymentOrder::getStatus,
                        PaymentConstants.PAY_STATUS_CREATED, PaymentConstants.PAY_STATUS_PAYING)
                .set(PaymentOrder::getStatus, PaymentConstants.PAY_STATUS_PAID)
                .set(PaymentOrder::getTransactionId, transactionId)
                .set(PaymentOrder::getPaidAt, System.currentTimeMillis())
                .set(PaymentOrder::getLastError, (String) null));
        if (rows == 0) {
            return false; // 并发：被别人推进了
        }
        order.setStatus(PaymentConstants.PAY_STATUS_PAID);
        order.setTransactionId(transactionId);
        bizRegistry.resolve(order.getBusinessType()).onPaySuccess(order);
        log.info("[PAY-SM] 支付成功落地 outTradeNo={} biz={} bizId={} txn={}",
                outTradeNo, order.getBusinessType(), order.getBusinessId(), transactionId);
        return true;
    }

    /**
     * 支付关闭落地（幂等）。返回是否首次推进。
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean markClosed(String outTradeNo) {
        PaymentOrder order = paymentOrderMapper.selectOne(
                Wrappers.<PaymentOrder>lambdaQuery().eq(PaymentOrder::getOutTradeNo, outTradeNo));
        if (order == null) {
            return false;
        }
        if (PaymentConstants.PAY_STATUS_CLOSED.equals(order.getStatus())
                || PaymentConstants.PAY_STATUS_PAID.equals(order.getStatus())) {
            return false;
        }
        int rows = paymentOrderMapper.update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .eq(PaymentOrder::getId, order.getId())
                .in(PaymentOrder::getStatus,
                        PaymentConstants.PAY_STATUS_CREATED, PaymentConstants.PAY_STATUS_PAYING)
                .set(PaymentOrder::getStatus, PaymentConstants.PAY_STATUS_CLOSED));
        if (rows == 0) {
            return false;
        }
        order.setStatus(PaymentConstants.PAY_STATUS_CLOSED);
        bizRegistry.resolve(order.getBusinessType()).onPayClosed(order);
        log.info("[PAY-SM] 支付关闭落地 outTradeNo={} biz={} bizId={}",
                outTradeNo, order.getBusinessType(), order.getBusinessId());
        return true;
    }

    /* ===================== 退款状态机 ===================== */

    /**
     * 原子预留退款额度（防超额）。成功返回 true；超额/订单非终态可退则返回 false。
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean reserveRefund(String outTradeNo, int refundFen) {
        int rows = paymentOrderMapper.update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .eq(PaymentOrder::getOutTradeNo, outTradeNo)
                .in(PaymentOrder::getStatus,
                        PaymentConstants.PAY_STATUS_PAID, PaymentConstants.PAY_STATUS_REFUNDING)
                // 剩余可退 = amount - refunded，必须 >= 本次（refundFen 已做 >0 校验，占位符参数化绑定）
                .apply("(amount_fen - COALESCE(refunded_fen,0)) >= {0}", refundFen)
                .setSql(true, "refunded_fen = COALESCE(refunded_fen,0) + {0}", refundFen)
                .set(PaymentOrder::getStatus, PaymentConstants.PAY_STATUS_REFUNDING));
        return rows > 0;
    }

    /**
     * 释放退款预留（退款关闭/失败时调用，把钱还回可退额度）。
     */
    @Transactional(rollbackFor = Exception.class)
    public void releaseRefund(String outTradeNo, int refundFen, boolean fullyRefunded) {
        var update = Wrappers.<PaymentOrder>lambdaUpdate()
                .eq(PaymentOrder::getOutTradeNo, outTradeNo)
                .setSql(true, "refunded_fen = GREATEST(COALESCE(refunded_fen,0) - {0}, 0)", refundFen);
        if (!fullyRefunded) {
            // 仍剩可退额度 → 回到 paid
            update.set(PaymentOrder::getStatus, PaymentConstants.PAY_STATUS_PAID);
        }
        paymentOrderMapper.update(null, update);
    }

    /**
     * 退款结果落地（幂等）。根据微信状态推进退款单 + 释放/保持预留 + 分发业务事件。
     */
    @Transactional(rollbackFor = Exception.class)
    public void applyRefundResult(PaymentRefund refund, String wxStatus) {
        String localStatus = PaymentConstants.mapWxRefundStatus(wxStatus);
        PaymentOrder order = paymentOrderMapper.selectOne(
                Wrappers.<PaymentOrder>lambdaQuery().eq(PaymentOrder::getId, refund.getPaymentOrderId()));
        String bizType = refund.getBusinessType();
        Long bizId = refund.getBusinessId();

        if (PaymentConstants.REFUND_STATUS_SUCCESS.equals(localStatus)) {
            refund.setStatus(PaymentConstants.REFUND_STATUS_SUCCESS);
            refund.setSuccessAt(System.currentTimeMillis());
            paymentRefundMapper.updateById(refund);
            if (order != null) {
                boolean fully = order.getAmountFen() != null
                        && order.getAmountFen().equals(order.getRefundedFen());
                String next = fully ? PaymentConstants.PAY_STATUS_REFUNDED : PaymentConstants.PAY_STATUS_REFUNDING;
                paymentOrderMapper.update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                        .eq(PaymentOrder::getId, order.getId())
                        .set(PaymentOrder::getStatus, next));
            }
            bizRegistry.resolve(bizType).onRefundSuccess(refund);
            log.info("[PAY-SM] 退款成功落地 outRefundNo={} biz={} bizId={}", refund.getOutRefundNo(), bizType, bizId);
        } else if (PaymentConstants.REFUND_STATUS_CLOSED.equals(localStatus)) {
            // 微信侧关闭（钱没退出去）：释放预留
            refund.setStatus(PaymentConstants.REFUND_STATUS_CLOSED);
            paymentRefundMapper.updateById(refund);
            if (order != null) {
                releaseRefund(order.getOutTradeNo(), refund.getRefundFen(), false);
            }
            bizRegistry.resolve(bizType).onRefundFailed(refund);
            log.warn("[PAY-SM] 退款关闭(钱未退) outRefundNo={} biz={} bizId={}", refund.getOutRefundNo(), bizType, bizId);
        } else if (PaymentConstants.REFUND_STATUS_ABNORMAL.equals(localStatus)) {
            // 异常：钱可能已退也可能未退，保留预留 + 人工介入，不释放
            refund.setStatus(PaymentConstants.REFUND_STATUS_ABNORMAL);
            paymentRefundMapper.updateById(refund);
            bizRegistry.resolve(bizType).onRefundFailed(refund);
            log.error("[PAY-SM] 退款异常(需人工) outRefundNo={} biz={} bizId={}", refund.getOutRefundNo(), bizType, bizId);
        }
        // PROCESSING：保持，等待下次回调/查单
    }

    /* ===================== 转账状态机 ===================== */

    /**
     * 转账结果落地（幂等）。WAIT_USER_CONFIRM 会持久化 package_info 以便前端拉起确认收款。
     */
    @Transactional(rollbackFor = Exception.class)
    public void applyTransferResult(PaymentTransfer transfer, String wxState,
                                    String transferBillNo, String packageInfo, String failReason) {
        if (wxState == null) {
            wxState = PaymentConstants.TRANSFER_STATUS_PROCESSING;
        }
        String localStatus = PaymentConstants.mapWxTransferState(wxState);
        String old = transfer.getStatus();
        if (localStatus.equals(old)
                && !(PaymentConstants.TRANSFER_STATUS_WAIT_USER_CONFIRM.equals(localStatus) && packageInfo != null)) {
            return; // 无变化，幂等跳过（避免重复分发业务事件）
        }
        transfer.setStatus(localStatus);
        if (transferBillNo != null) {
            transfer.setTransferBillNo(transferBillNo);
        }
        if (packageInfo != null) {
            transfer.setPackageInfo(packageInfo); // 持续刷新，前端用最新 package_info 拉起
        }
        if (failReason != null) {
            transfer.setFailReason(failReason);
        }
        if (PaymentConstants.TRANSFER_STATUS_SUCCESS.equals(localStatus)) {
            transfer.setSuccessAt(System.currentTimeMillis());
        }
        paymentTransferMapper.updateById(transfer);

        PaymentBizHandler handler = bizRegistry.resolve(transfer.getBusinessType());
        PaymentTransfer snapshot = transfer;
        switch (localStatus) {
            case PaymentConstants.TRANSFER_STATUS_WAIT_USER_CONFIRM ->
                    handler.onTransferWaitUserConfirm(snapshot);
            case PaymentConstants.TRANSFER_STATUS_SUCCESS -> handler.onTransferSuccess(snapshot);
            case PaymentConstants.TRANSFER_STATUS_FAILED, PaymentConstants.TRANSFER_STATUS_CANCELLED ->
                    handler.onTransferFailed(snapshot);
            default -> { /* accepted/processing：继续等待，不分发 */ }
        }
        log.info("[PAY-SM] 转账落地 outBillNo={} wx={} local={} biz={} bizId={}",
                transfer.getOutBillNo(), wxState, localStatus, transfer.getBusinessType(), transfer.getBusinessId());
    }

    /* ===================== 台账写操作（事务内） ===================== */

    @Transactional(rollbackFor = Exception.class)
    public void insertPayment(PaymentOrder order) {
        paymentOrderMapper.insert(order);
    }

    @Transactional(rollbackFor = Exception.class)
    public void markPaying(String outTradeNo) {
        paymentOrderMapper.update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .eq(PaymentOrder::getOutTradeNo, outTradeNo)
                .in(PaymentOrder::getStatus, PaymentConstants.PAY_STATUS_CREATED, PaymentConstants.PAY_STATUS_PAYING)
                .set(PaymentOrder::getStatus, PaymentConstants.PAY_STATUS_PAYING));
    }

    @Transactional(rollbackFor = Exception.class)
    public void markError(String outTradeNo, String msg) {
        paymentOrderMapper.update(null, Wrappers.<PaymentOrder>lambdaUpdate()
                .eq(PaymentOrder::getOutTradeNo, outTradeNo)
                .set(PaymentOrder::getLastError, msg));
    }

    @Transactional(rollbackFor = Exception.class)
    public void insertRefund(PaymentRefund refund) {
        paymentRefundMapper.insert(refund);
    }

    @Transactional(rollbackFor = Exception.class)
    public void updateRefund(PaymentRefund refund) {
        paymentRefundMapper.updateById(refund);
    }

    @Transactional(rollbackFor = Exception.class)
    public void insertTransfer(PaymentTransfer transfer) {
        paymentTransferMapper.insert(transfer);
    }

    /* ===================== 查询（对账/前端轮询） ===================== */

    public PaymentOrder findPaymentByOutTradeNo(String outTradeNo) {
        return paymentOrderMapper.selectOne(
                Wrappers.<PaymentOrder>lambdaQuery().eq(PaymentOrder::getOutTradeNo, outTradeNo));
    }

    /** 取某业务最新一笔（含全部状态）支付单，用于幂等复用。 */
    public PaymentOrder findPaymentByBusiness(String businessType, Long businessId) {
        LambdaQueryWrapper<PaymentOrder> q = Wrappers.<PaymentOrder>lambdaQuery()
                .eq(PaymentOrder::getBusinessType, businessType)
                .eq(PaymentOrder::getBusinessId, businessId)
                .orderByDesc(PaymentOrder::getId)
                .last("limit 1");
        List<PaymentOrder> list = paymentOrderMapper.selectList(q);
        return list.isEmpty() ? null : list.get(0);
    }

    public PaymentRefund findRefundByOutRefundNo(String outRefundNo) {
        return paymentRefundMapper.selectOne(
                Wrappers.<PaymentRefund>lambdaQuery().eq(PaymentRefund::getOutRefundNo, outRefundNo));
    }

    public PaymentRefund findLatestRefund(String businessType, Long businessId, String outTradeNo) {
        List<PaymentRefund> list = paymentRefundMapper.selectList(Wrappers.<PaymentRefund>lambdaQuery()
                .eq(PaymentRefund::getBusinessType, businessType)
                .eq(PaymentRefund::getBusinessId, businessId)
                .eq(PaymentRefund::getOutTradeNo, outTradeNo)
                .orderByDesc(PaymentRefund::getId)
                .last("limit 1"));
        return list.isEmpty() ? null : list.get(0);
    }

    /** 查某笔业务下、指定金额、处于 processing 的最新退款单（退款幂等复用用）。 */
    public PaymentRefund findProcessingRefund(String businessType, Long businessId, int refundFen, String outTradeNo) {
        return paymentRefundMapper.selectOne(Wrappers.<PaymentRefund>lambdaQuery()
                .eq(PaymentRefund::getBusinessType, businessType)
                .eq(PaymentRefund::getBusinessId, businessId)
                .eq(PaymentRefund::getRefundFen, refundFen)
                .eq(PaymentRefund::getOutTradeNo, outTradeNo)
                .eq(PaymentRefund::getStatus, PaymentConstants.REFUND_STATUS_PROCESSING));
    }

    public PaymentTransfer findTransferByOutBillNo(String outBillNo) {
        return paymentTransferMapper.selectOne(
                Wrappers.<PaymentTransfer>lambdaQuery().eq(PaymentTransfer::getOutBillNo, outBillNo));
    }

    /**
     * 查某笔业务最新一笔转账单（前端轮询确认收款结果用）。
     */
    public PaymentTransfer latestTransfer(String businessType, Long businessId) {
        LambdaQueryWrapper<PaymentTransfer> q = Wrappers.<PaymentTransfer>lambdaQuery()
                .eq(PaymentTransfer::getBusinessType, businessType)
                .eq(PaymentTransfer::getBusinessId, businessId)
                .orderByDesc(PaymentTransfer::getId)
                .last("limit 1");
        List<PaymentTransfer> list = paymentTransferMapper.selectList(q);
        return list.isEmpty() ? null : list.get(0);
    }

    /**
     * 取待对账的支付单（未终态且已过期）用于定时关单。
     */
    public List<PaymentOrder> pendingPaymentOrders(long now) {
        return paymentOrderMapper.selectPending(now, 200);
    }

    /**
     * 取对账中（非终态）的转账单与退款单。
     */
    public List<PaymentTransfer> pendingTransfers() {
        return paymentTransferMapper.selectPending(200);
    }

    public List<PaymentRefund> pendingRefunds() {
        return paymentRefundMapper.selectPending(200);
    }

    /** 加分布式锁，避免对账任务与回调/请求并发抢同一单。 */
    public boolean tryLock(String key, long seconds) {
        return Boolean.TRUE.equals(stringRedisTemplate.opsForValue()
                .setIfAbsent(key, "1", java.time.Duration.ofSeconds(seconds)));
    }

    public void unlock(String key) {
        stringRedisTemplate.delete(key);
    }

    /** 校验金额，避免任何 0/负金额进入资金链路。 */
    static void checkAmount(int amountFen) {
        if (amountFen <= 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "资金金额必须大于 0 分");
        }
    }
}
