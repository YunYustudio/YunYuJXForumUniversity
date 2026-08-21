package yunyu.jxforum.core.errand.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 跑腿订单（数据库设计文档 4.16）。
 * <p>全生命周期含支付/转账/退款/评价，状态机完整落地：
 * 发布 → 支付 → 接单 → 开始 → 送达 → 确认 → 转账 → 完成 / 取消退款。
 * <p>支付/转账/退款通过 {@code PaymentClient} 抽象，dev 环境 mock 模式模拟成功，
 * prod 环境接入微信支付 V3 API（JSAPI 统一下单 / 商家转账 / 退款）。
 */
@Data
@TableName("yunyu_compus_core_errand_order")
public class ErrandOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String orderNo;

    private String title;

    /** 跑腿类型：FETCH=代取 / SEND=代送 / HELP=代办。 */
    private String type;

    /** 赏金(分)。 */
    private Integer priceFen;

    /** 平台手续费(分)；按 sys_config 费率计算，优惠券可免。 */
    private Integer commissionFen;

    /** 发单人实付(分)=price+commission（优惠券仅将 commission 归零，不从总额扣减）。 */
    private Integer totalPayFen;

    private String pickup;

    private String delivery;

    private BigDecimal pickupLatitude;

    private BigDecimal pickupLongitude;

    private BigDecimal deliveryLatitude;

    private BigDecimal deliveryLongitude;

    private String detail;

    private Long schoolId;

    private Long campusId;

    private Long publisherId;

    private String publisherName;

    private Long runnerId;

    private String runnerName;

    /** pending_payment/waiting_runner/accepted/in_progress/waiting_confirm/transfer_processing/completed/cancelled。 */
    private String status;

    private String cancelReason;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    /** 接单截止时间；超时扫描据此取消。 */
    private Long deadlineAt;

    private Long paidAt;

    private Long acceptedAt;

    private Long deliveredAt;

    private Long confirmedAt;

    private Long settledAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;

    /* ---------- 资金链路字段（PaymentClient 抽象，mock 模式模拟成功） ---------- */
    private String paymentStatus;

    private String paymentOutTradeNo;

    private String paymentTransactionId;

    private String transferStatus;

    private String transferOutBillNo;

    private String transferBillNo;

    private String transferFailReason;

    /** 商户退款单号（out_refund_no），用于退款对账关联。 */
    private String outRefundNo;

    private String refundStatus;

    private String refundId;

    private Integer refundFen;

    private String refundReason;

    private String refundFailReason;

    private Long refundSuccessAt;

    private Integer runnerCompensationFen;

    private Integer cancelPenaltyPct;

    private Integer cancelFreeSecs;

    private Integer completeTimeoutMins;

    private Integer deliveryRadiusMeters;

    private Long couponId;

    private String finishRemark;

    /** 完成凭证图片（JSON 文本）。 */
    private String finishImages;

    private Integer rating;

    private String reviewContent;

    private Long reviewedAt;

    private String sourceSystem;
}
