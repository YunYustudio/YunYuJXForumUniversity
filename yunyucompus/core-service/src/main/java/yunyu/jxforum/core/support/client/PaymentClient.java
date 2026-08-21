package yunyu.jxforum.core.support.client;

/**
 * 微信支付「通道层」抽象：只负责与微信服务器交互，<b>不含任何业务语义、不碰数据库</b>。
 *
 * <p>分层约定：
 * <pre>
 *   业务域（跑腿/会员/商城…）
 *        ↓ 只依赖
 *   支付中心 PaymentService  —— 支付单留痕、状态机、幂等、对账、业务路由
 *        ↓ 只依赖
 *   通道层 PaymentClient     —— 微信 V3 API 调用（本接口）
 * </pre>
 *
 * <p>设计要点：
 * <ul>
 *   <li>所有金额一律用 <b>int 分</b>，杜绝 {@code BigDecimal}/{@code double} 在资金链路上的精度风险</li>
 *   <li>调用失败一律抛异常（{@code BizException}），<b>不返回"假成功"</b>；
 *       "受理成功但结果未知"通过结果对象里的 {@code state} 表达，由支付中心决定是否轮询</li>
 *   <li>提供全套「查」接口，用于回调丢失时的主动对账兜底——这是资金系统能否稳定上线的关键</li>
 * </ul>
 *
 * @author 蕴宇数字智创工作室
 */
public interface PaymentClient {

    /** 当前是否为真实通道（false = mock，用于本地联调）。 */
    boolean realMode();

    /* ==================== 支付 ==================== */

    /**
     * JSAPI 统一下单，返回小程序端 {@code wx.requestPayment} 所需的全部参数。
     *
     * @throws yunyu.jxforum.common.exception.BizException 下单失败（含微信业务错误码）
     */
    PrepayResult prepay(PrepayCommand command);

    /**
     * 按商户订单号查询支付单（主动对账用，回调丢失时的唯一真相来源）。
     *
     * @return 查询结果；订单在微信侧不存在时返回 {@code null}
     */
    TradeQueryResult queryTrade(String outTradeNo);

    /** 关闭未支付订单（超时未支付时调用，避免用户后续误付）。 */
    void closeTrade(String outTradeNo);

    /* ==================== 退款 ==================== */

    /** 申请退款（微信侧异步处理，最终结果以回调 / 查询为准）。 */
    RefundResult refund(RefundCommand command);

    /**
     * 按商户退款单号查询退款。
     *
     * @return 查询结果；不存在时返回 {@code null}
     */
    RefundQueryResult queryRefund(String outRefundNo);

    /* ==================== 商家转账到零钱（新版 transfer-bills） ==================== */

    /**
     * 发起商家转账。
     *
     * <p><b>新版接口与旧版批量转账的本质差异</b>：绝大多数场景下微信会要求
     * <b>收款用户在小程序内主动确认收款</b>（{@code state=WAIT_USER_CONFIRM}），
     * 此时必须把返回的 {@code packageInfo} 透传给前端，
     * 由前端调用 {@code wx.requestMerchantTransfer} 拉起确认页，否则钱永远到不了账。
     */
    TransferResult transfer(TransferCommand command);

    /**
     * 按商户转账单号查询转账单。
     *
     * @return 查询结果；不存在时返回 {@code null}
     */
    TransferQueryResult queryTransfer(String outBillNo);

    /**
     * 撤销转账单（仅 {@code WAIT_USER_CONFIRM}/{@code ACCEPTED} 等未终态可撤）。
     * <p>用于收款人长期不确认收款时把资金退回商户余额，避免钱悬在半空。
     *
     * @return 撤销后的状态（CANCELLING / CANCELLED）
     */
    String cancelTransfer(String outBillNo);

    /* ==================== 命令对象 ==================== */

    /**
     * JSAPI 下单命令。
     *
     * @param outTradeNo  商户订单号（≤32 位，全局唯一）
     * @param amountFen   金额（分，&gt;0）
     * @param openid      支付者 openid（须与下单 appid 匹配）
     * @param description 商品描述（≤127 字符）
     * @param attach      附加数据，原样回传于支付回调（此处放 businessType:businessId 便于排障）
     * @param expireAt    订单失效时间戳（毫秒），null 表示使用默认
     */
    record PrepayCommand(String outTradeNo, int amountFen, String openid,
                         String description, String attach, Long expireAt) {
    }

    /**
     * 退款命令。
     *
     * @param outTradeNo  原支付单商户订单号
     * @param outRefundNo 商户退款单号（≤64 位，全局唯一）
     * @param refundFen   本次退款金额（分）
     * @param totalFen    原订单总金额（分）——微信强校验，必须与下单金额一致
     * @param reason      退款原因（≤80 字符）
     */
    record RefundCommand(String outTradeNo, String outRefundNo, int refundFen,
                         int totalFen, String reason) {
    }

    /**
     * 转账命令。
     *
     * @param outBillNo 商户单号（≤32 位，全局唯一）
     * @param amountFen 转账金额（分）
     * @param openid    收款用户 openid
     * @param userName  收款用户真实姓名；单笔 ≥2000 元时<b>必填</b>，会自动做 RSA-OAEP 加密后再上送
     * @param remark    转账备注（≤32 字符，用户可见）
     */
    record TransferCommand(String outBillNo, int amountFen, String openid,
                           String userName, String remark) {
    }

    /* ==================== 结果对象 ==================== */

    /**
     * 下单结果。除 {@code prepayId} 外，其余字段可直接下发给小程序调起支付。
     */
    record PrepayResult(String prepayId, String appId, String timeStamp, String nonceStr,
                        String packageVal, String signType, String paySign) {
    }

    /**
     * 支付单查询结果。
     *
     * @param tradeState SUCCESS / REFUND / NOTPAY / CLOSED / REVOKED / USERPAYING / PAYERROR
     */
    record TradeQueryResult(String tradeState, String tradeStateDesc, String transactionId,
                            Integer totalFen, Integer payerTotalFen, String successTime,
                            String attach) {
        public boolean paid() {
            return "SUCCESS".equals(tradeState);
        }

        /** 终态失败（不会再变成成功，可以安全关单/取消）。 */
        public boolean closed() {
            return "CLOSED".equals(tradeState) || "REVOKED".equals(tradeState)
                    || "PAYERROR".equals(tradeState);
        }
    }

    /**
     * 退款受理/查询结果。
     *
     * @param status SUCCESS / CLOSED / PROCESSING / ABNORMAL
     */
    record RefundResult(String refundId, String status, Integer refundFen, String successTime) {
        public boolean success() {
            return "SUCCESS".equals(status);
        }

        public boolean processing() {
            return "PROCESSING".equals(status);
        }
    }

    /** 退款查询结果（与受理结果同构，单独命名避免语义混淆）。 */
    record RefundQueryResult(String refundId, String status, Integer refundFen, String successTime) {
    }

    /**
     * 转账受理结果。
     *
     * @param state       ACCEPTED / PROCESSING / WAIT_USER_CONFIRM / TRANSFERING / SUCCESS / FAIL / CANCELING / CANCELLED
     * @param packageInfo 跳转领取页面的封装信息，{@code WAIT_USER_CONFIRM} 时必须下发给前端
     */
    record TransferResult(String transferBillNo, String state, String packageInfo, String createTime) {
        /** 是否需要收款人在小程序内确认收款。 */
        public boolean needUserConfirm() {
            return "WAIT_USER_CONFIRM".equals(state);
        }

        public boolean success() {
            return "SUCCESS".equals(state);
        }

        /** 终态失败：钱没出去，可安全重新发起或回滚业务。 */
        public boolean failed() {
            return "FAIL".equals(state) || "CANCELLED".equals(state);
        }
    }

    /** 转账查询结果。 */
    record TransferQueryResult(String transferBillNo, String state, String failReason,
                               Integer amountFen, String packageInfo) {
        public boolean success() {
            return "SUCCESS".equals(state);
        }

        public boolean failed() {
            return "FAIL".equals(state) || "CANCELLED".equals(state);
        }

        public boolean needUserConfirm() {
            return "WAIT_USER_CONFIRM".equals(state);
        }
    }
}
