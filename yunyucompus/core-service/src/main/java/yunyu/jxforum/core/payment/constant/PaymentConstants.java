package yunyu.jxforum.core.payment.constant;

/**
 * 支付中心常量（状态机、业务类型、通道）。
 * <p>仅放支付域枚举字面量，避免散落硬编码。
 */
public final class PaymentConstants {

    private PaymentConstants() {
    }

    /* ---------- 业务类型 business_type ---------- */
    public static final String BIZ_ERRAND = "errand";
    public static final String BIZ_MEMBER = "member";
    public static final String BIZ_RECHARGE = "recharge";
    public static final String BIZ_MALL = "mall";

    /* ---------- 通道 channel ---------- */
    public static final String CHANNEL_WECHAT = "wechat";

    /* ---------- 支付单状态 payment_order.status ---------- */
    public static final String PAY_STATUS_CREATED = "created";
    public static final String PAY_STATUS_PAYING = "paying";
    public static final String PAY_STATUS_PAID = "paid";
    public static final String PAY_STATUS_CLOSED = "closed";
    public static final String PAY_STATUS_REFUNDING = "refunding";
    public static final String PAY_STATUS_REFUNDED = "refunded";

    /* ---------- 退款单状态 payment_refund.status ---------- */
    public static final String REFUND_STATUS_PROCESSING = "processing";
    public static final String REFUND_STATUS_SUCCESS = "success";
    public static final String REFUND_STATUS_CLOSED = "closed";
    public static final String REFUND_STATUS_ABNORMAL = "abnormal";

    /* ---------- 转账单状态 payment_transfer.status ---------- */
    public static final String TRANSFER_STATUS_ACCEPTED = "accepted";
    public static final String TRANSFER_STATUS_PROCESSING = "processing";
    public static final String TRANSFER_STATUS_WAIT_USER_CONFIRM = "waiting_user_confirm";
    public static final String TRANSFER_STATUS_SUCCESS = "success";
    public static final String TRANSFER_STATUS_FAILED = "failed";
    public static final String TRANSFER_STATUS_CANCELLED = "cancelled";

    /** 微信侧转账状态 → 我方状态 的映射（transfer-bills 接口/回调）。 */
    public static String mapWxTransferState(String wxState) {
        if (wxState == null) {
            return TRANSFER_STATUS_PROCESSING;
        }
        return switch (wxState) {
            case "ACCEPTED" -> TRANSFER_STATUS_ACCEPTED;
            case "PROCESSING", "TRANSFERING" -> TRANSFER_STATUS_PROCESSING;
            case "WAIT_USER_CONFIRM" -> TRANSFER_STATUS_WAIT_USER_CONFIRM;
            case "SUCCESS" -> TRANSFER_STATUS_SUCCESS;
            case "FAIL" -> TRANSFER_STATUS_FAILED;
            case "CANCELING", "CANCELLED" -> TRANSFER_STATUS_CANCELLED;
            default -> TRANSFER_STATUS_PROCESSING;
        };
    }

    /** 微信侧退款状态 → 我方状态 的映射。 */
    public static String mapWxRefundStatus(String wxStatus) {
        if (wxStatus == null) {
            return REFUND_STATUS_PROCESSING;
        }
        return switch (wxStatus) {
            case "SUCCESS" -> REFUND_STATUS_SUCCESS;
            case "CHANGE" -> REFUND_STATUS_PROCESSING;
            case "REFUNDCLOSE", "CLOSED" -> REFUND_STATUS_CLOSED;
            case "FAIL", "ABNORMAL" -> REFUND_STATUS_ABNORMAL;
            default -> REFUND_STATUS_PROCESSING;
        };
    }
}
