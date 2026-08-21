package yunyu.jxforum.core.errand.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import yunyu.jxforum.core.payment.service.PaymentService;

/**
 * 支付下单结果视图：业务订单 + 微信调起支付参数。
 * <p>前端拿 {@code prepayId/paySign/packageVal/nonceStr/timeStamp/appId} 调 {@code wx.requestPayment}。
 */
@Data
@Schema(description = "跑腿下单支付结果")
public class ErrandOrderPayVO {

    @Schema(description = "订单视图")
    private ErrandOrderVO order;

    @Schema(description = "商户单号（out_trade_no）")
    private String outTradeNo;

    @Schema(description = "支付金额(分)")
    private Integer amountFen;

    @Schema(description = "微信预支付ID")
    private String prepayId;

    @Schema(description = "调起支付 appId")
    private String appId;

    @Schema(description = "时间戳(秒)")
    private String timeStamp;

    @Schema(description = "随机串")
    private String nonceStr;

    @Schema(description = "包（prepay_id=...）")
    private String packageVal;

    @Schema(description = "签名类型")
    private String signType;

    @Schema(description = "支付签名")
    private String paySign;

    public static ErrandOrderPayVO of(ErrandOrderVO order, PaymentService.PrepayVO prepay) {
        ErrandOrderPayVO vo = new ErrandOrderPayVO();
        vo.setOrder(order);
        vo.setOutTradeNo(prepay.outTradeNo());
        vo.setAmountFen(prepay.amountFen());
        vo.setPrepayId(prepay.prepayId());
        vo.setAppId(prepay.appId());
        vo.setTimeStamp(prepay.timeStamp());
        vo.setNonceStr(prepay.nonceStr());
        vo.setPackageVal(prepay.packageVal());
        vo.setSignType(prepay.signType());
        vo.setPaySign(prepay.paySign());
        return vo;
    }
}
