package yunyu.jxforum.core.errand.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.core.errand.dto.AdminErrandOrderQuery;
import yunyu.jxforum.core.errand.dto.ErrandCancelRequest;
import yunyu.jxforum.core.errand.dto.ErrandDeliverRequest;
import yunyu.jxforum.core.errand.dto.ErrandOrderCreateRequest;
import yunyu.jxforum.core.errand.dto.ErrandOrderQuery;
import yunyu.jxforum.core.errand.entity.ErrandOrder;
import yunyu.jxforum.core.errand.vo.ErrandOrderPayVO;
import yunyu.jxforum.core.errand.vo.ErrandOrderVO;
import yunyu.jxforum.core.errand.vo.ErrandTransferVO;
import yunyu.jxforum.core.payment.entity.PaymentOrder;
import yunyu.jxforum.core.payment.entity.PaymentRefund;
import yunyu.jxforum.core.payment.entity.PaymentTransfer;
import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 跑腿订单服务（设计文档 4.1）。
 * <p>包含完整状态机：发布 → 支付 → 接单 → 开始 → 送达 → 确认 → 转账 → 完成 / 取消退款。
 * <p>支付/转账/退款通过 {@link yunyu.jxforum.core.support.client.PaymentClient} 抽象，
 * dev 环境 mock 模式模拟成功，prod 环境接入微信支付 V3 API。
 */
public interface ErrandOrderService {

    /** 发布订单（→ pending_payment）。 */
    ErrandOrderVO create(Long userId, ErrandOrderCreateRequest request);

    /** 支付（通过支付中心 PaymentService，返回微信调起支付参数）。 */
    ErrandOrderPayVO pay(Long userId, Long orderId);

    /** 接单（校验跑腿员校园认证 + 实名认证 + 校区匹配 + 分布式锁防重复）。 */
    ErrandOrderVO accept(Long userId, Long orderId);

    /** 开始执行（accepted → in_progress，架构 7.4 状态机中间态）。 */
    ErrandOrderVO start(Long userId, Long orderId);

    /** 提交完成凭证（in_progress → waiting_confirm）。 */
    ErrandOrderVO deliver(Long userId, Long orderId, ErrandDeliverRequest request);

    /** 确认收货（waiting_confirm → transfer_processing，通过支付中心发起商家转账）。 */
    ErrandTransferVO confirm(Long userId, Long orderId);

    /** 取消订单（发单人/接单人按状态分流，通过 PaymentClient 退款）。 */
    void cancel(Long userId, Long orderId, ErrandCancelRequest request);

    /** 跑腿大厅（待接单列表）。 */
    PageResult<ErrandOrderVO> feed(ErrandOrderQuery query, Long userId);

    /** 我的订单（role=publisher|runner）。 */
    PageResult<ErrandOrderVO> myOrders(Long userId, String role, PageQuery query);

    /** 管理后台分页。 */
    PageResult<ErrandOrderVO> adminPage(AdminErrandOrderQuery query);

    /** 管理后台取消。 */
    void adminCancel(Long adminId, Long orderId, String reason);

    /** 订单详情（含发布人/接单人摘要、归属标记、内嵌评价）。 */
    ErrandOrderVO detail(Long orderId, Long userId);

    /** 取订单，不存在抛 TRADE_ORDER_NOT_FOUND。 */
    ErrandOrder requireOrder(Long orderId);

    /* ---------- 资金链路回调（由支付中心 PaymentBizHandler 在同事务内回调） ---------- */

    /** 支付成功：pending_payment → waiting_runner（幂等）。 */
    void confirmPay(PaymentOrder order);

    /** 转账成功：transfer_processing → completed（幂等）。 */
    void confirmTransfer(PaymentTransfer transfer);

    /** 转账失败：标记 transfer_status=failed，停留 transfer_processing 待重试。 */
    void confirmTransferFail(PaymentTransfer transfer);

    /** 退款成功：更新 refund_status=success。 */
    void confirmRefund(PaymentRefund refund);

    /** 退款失败/关闭：更新 refund_status=abnormal。 */
    void confirmRefundFail(PaymentRefund refund);

    /* ---------- 资金链路重试（定时任务或人工触发） ---------- */

    /**
     * 重试失败转账：对 transfer_status=FAILED 且订单处于 transfer_processing 的订单重新发起转账。
     * @return 重试成功的条数
     */
    int retryFailedTransfers();

    /**
     * 重试异常退款：对 refund_status=ABNORMAL 的订单重新发起退款。
     * @return 重试成功的条数
     */
    int retryAbnormalRefunds();

    /**
     * 补偿“业务订单已取消，但微信支付随后成功”的竞态订单。
     * 扫描结果必须幂等，允许多实例定时任务和支付回调并发执行。
     * @return 本轮已发起或已确认成功的退款数
     */
    int reconcileCancelledPaidOrders();

    /**
     * 系统自动确认收货（超时未确认，定时任务触发）。
     * 与用户确认逻辑一致，但跳过 ownership 校验。
     * @param orderId 订单ID
     */
    void systemAutoConfirm(Long orderId);
}
