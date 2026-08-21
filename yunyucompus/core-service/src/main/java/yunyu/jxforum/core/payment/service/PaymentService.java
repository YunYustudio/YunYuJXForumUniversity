package yunyu.jxforum.core.payment.service;

import yunyu.jxforum.core.payment.entity.PaymentOrder;
import yunyu.jxforum.core.payment.entity.PaymentRefund;
import yunyu.jxforum.core.payment.entity.PaymentTransfer;

/**
 * 支付中心（统一支付编排器）。
 *
 * <p>本接口是「业务域」与「微信通道」之间唯一的门面：
 * <pre>
 *   业务域（跑腿/会员/充值/商城…）
 *        ↓ 只依赖 PaymentService（createPayment / createTransfer / refund …）
 *   支付中心 PaymentService  —— 支付单留痕、状态机、幂等、对账、业务路由
 *        ↓ 只依赖 PaymentClient（纯微信 API，不碰业务/DB）
 *   通道层 PaymentClient
 * </pre>
 *
 * <p><b>资金安全铁律（实现层强制）</b>：
 * <ul>
 *   <li>所有金额一律 {@code int} 分；</li>
 *   <li>微信调用失败一律抛异常，<b>绝不返回"假成功"</b>；</li>
 *   <li>"受理成功但结果未知"用结果对象的 {@code state} 表达，由对账任务决定是否轮询；</li>
 *   <li>回调/查单是资金真相来源，且全部<b>幂等</b>（条件更新 + 同事务业务分发）。</li>
 * </ul>
 *
 * @author 蕴宇数字智创工作室
 */
public interface PaymentService {

    /* ===================== 支付 ===================== */

    /**
     * 创建支付单并发起 JSAPI 统一下单。
     *
     * <p>幂等：同一 {@code (businessType, businessId)} 已存在未支付单时，复用其 {@code out_trade_no} 重新下单，
     * 金额不一致则抛 {@code TRADE_PAY_REPEATED}；已支付则直接抛 {@code TRADE_PAY_REPEATED}。
     *
     * @param command 业务维度入参（业务类型/业务主键/付款人/金额分/描述）
     * @return 前端调起支付所需参数（prepayId、paySign 等）+ 本次商户单号
     */
    PaymentService.PrepayVO createPayment(PaymentService.CreatePaymentCommand command);

    /**
     * 支付结果落地（被回调控制器与对账任务共用）。
     * <p><b>幂等</b>：已 PAID 直接返回，不重复分发业务事件。
     *
     * @param outTradeNo 微信商户单号
     * @param transactionId 微信订单号（回调带）；查单推进时可为 null（方法内部用微信查单结果回填）
     */
    void handlePaySuccess(String outTradeNo, String transactionId);

    /**
     * 支付单关单落地（超时未支付 / 主动取消触发）。
     */
    void handlePayClosed(String outTradeNo);

    /**
     * 关闭微信侧支付单（超时未支付 / 主动取消触发），防止取消后用户仍可付款。
     * 内部先调微信关单，再 markClosed 本地台账；微信已无单则幂等跳过。
     */
    void closeTrade(String outTradeNo);

    /* ===================== 退款 ===================== */

    /**
     * 申请退款（金额原子预留，失败回滚预留，杜绝超额退款）。
     *
     * @return 退款台账（status=processing/success，以微信返回为准）
     */
    PaymentRefund refund(PaymentService.RefundCommand command);

    /**
     * 退款结果落地（被回调控制器与对账任务共用）。
     */
    void handleRefundResult(String outRefundNo);

    /* ===================== 商家转账到零钱（新版 transfer-bills） ===================== */

    /**
     * 创建商家转账单并发起。
     *
     * @return 转账台账（status 可能为 accepted/processing/waiting_user_confirm/success/failed）
     */
    PaymentTransfer createTransfer(PaymentService.CreateTransferCommand command);

    /**
     * 转账结果落地（被回调控制器与对账任务共用）。
     */
    void handleTransferResult(String outBillNo);

    /** 转账结果落地（对账路径：携带微信查单真实状态）。 */
    void handleTransferResult(String outBillNo, String wxState, String transferBillNo,
                              String packageInfo, String failReason);

    /** 退款结果落地（对账路径：携带微信查单真实状态）。 */
    void handleRefundResult(String outRefundNo, String wxStatus);

    /* ===================== 查询（对账/前端轮询兜底） ===================== */

    /**
     * 按商户单号查支付单。
     *
     * @return 不存在返回 null
     */
    PaymentOrder getPaymentByOutTradeNo(String outTradeNo);

    /**
     * 按业务（businessType + businessId）查最新一笔支付单（幂等复用/退款关联用）。
     *
     * @return 不存在返回 null
     */
    PaymentOrder getPaymentByBusiness(String businessType, Long businessId);

    /**
     * 按商户退款单号查退款单。
     */
    PaymentRefund getRefundByOutRefundNo(String outRefundNo);

    /** 按业务和原支付单查询最新退款，用于崩溃恢复时重新关联业务订单。 */
    PaymentRefund getLatestRefund(String businessType, Long businessId, String outTradeNo);

    /**
     * 按商户转账单号查转账单。
     */
    PaymentTransfer getTransferByOutBillNo(String outBillNo);

    /* ===================== 对账查询 ===================== */

    /** 待对账支付单（未终态且已过期）。 */
    java.util.List<PaymentOrder> pendingPaymentOrders(long now);

    /** 对账中转账单（非终态）。 */
    java.util.List<PaymentTransfer> pendingTransfers();

    /** 对账中退款单（非终态）。 */
    java.util.List<PaymentRefund> pendingRefunds();

    /* ===================== 前端轮询/确认收款 ===================== */

    /**
     * 前端在 {@code wx.requestPayment} 成功后主动来查支付结果（回调可能慢/丢）。
     * <p>real 模式会按微信查单结果推进台账；mock 模式直接返回本地台账。
     */
    PaymentOrder syncPayment(String outTradeNo);

    /**
     * 主动来查转账结果（重试任务 / 前端轮询兜底，回调可能慢或丢）。
     * <p>real 模式会按微信查单真实状态推进台账（不再只重放本地态，避免 FAILED 永远卡死）；
     * mock 模式直接返回本地台账。
     */
    PaymentTransfer syncTransfer(String outBillNo);

    /**
     * 主动来查退款结果（重试任务 / 前端轮询兜底，回调可能慢或丢）。
     * <p>real 模式会按微信查单真实状态推进台账（不再只重放本地态，避免 ABNORMAL 永远卡死）；
     * mock 模式直接返回本地台账。
     */
    PaymentRefund syncRefund(String outRefundNo);

    /** 取某业务最新一笔转账单（前端拿 package_info 调 wx.requestMerchantTransfer）。 */
    PaymentTransfer latestTransfer(String businessType, Long businessId);

    /* ===================== 命令 / 值对象 ===================== */

    record CreatePaymentCommand(String businessType, Long businessId, Long payerUserId,
                                String payerOpenid, int amountFen, String description) {
    }

    record PrepayVO(String paymentNo, String outTradeNo, int amountFen, String prepayId,
                    String appId, String timeStamp, String nonceStr, String packageVal,
                    String signType, String paySign) {
    }

    record RefundCommand(String businessType, Long businessId, String outTradeNo,
                         int refundFen, String reason) {
    }

    record CreateTransferCommand(String businessType, Long businessId,
                                 Long payerUserId, Long payeeUserId, String payeeOpenid,
                                 int amountFen, String userName, String remark) {
    }
}
