package yunyu.jxforum.core.payment.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import yunyu.jxforum.core.payment.entity.PaymentOrder;

/**
 * 支付单视图（脱敏）。
 * <p>仅暴露前端轮询所需字段，<b>不含</b>付款人 openid / 内部 userId 等隐私与内部标识，
 * 遵守架构 8.6.1「禁止直接把 entity 序列化出去」。
 */
@Data
@Schema(description = "支付单视图（脱敏）")
public class PaymentOrderVO {

    @Schema(description = "商户支付单号")
    private String outTradeNo;

    @Schema(description = "内部支付流水号")
    private String paymentNo;

    @Schema(description = "业务类型")
    private String businessType;

    @Schema(description = "业务ID")
    private Long businessId;

    @Schema(description = "支付通道")
    private String channel;

    @Schema(description = "金额(分)")
    private Integer amountFen;

    @Schema(description = "币种")
    private String currency;

    @Schema(description = "商品描述")
    private String description;

    @Schema(description = "支付状态")
    private String status;

    @Schema(description = "微信交易号")
    private String transactionId;

    @Schema(description = "支付成功时间(毫秒)")
    private Long paidAt;

    @Schema(description = "过期时间(毫秒)")
    private Long expireAt;

    @Schema(description = "已退金额(分)")
    private Integer refundedFen;

    public static PaymentOrderVO of(PaymentOrder o) {
        if (o == null) {
            return null;
        }
        PaymentOrderVO vo = new PaymentOrderVO();
        vo.setOutTradeNo(o.getOutTradeNo());
        vo.setPaymentNo(o.getPaymentNo());
        vo.setBusinessType(o.getBusinessType());
        vo.setBusinessId(o.getBusinessId());
        vo.setChannel(o.getChannel());
        vo.setAmountFen(o.getAmountFen());
        vo.setCurrency(o.getCurrency());
        vo.setDescription(o.getDescription());
        vo.setStatus(o.getStatus());
        vo.setTransactionId(o.getTransactionId());
        vo.setPaidAt(o.getPaidAt());
        vo.setExpireAt(o.getExpireAt());
        vo.setRefundedFen(o.getRefundedFen());
        return vo;
    }
}
