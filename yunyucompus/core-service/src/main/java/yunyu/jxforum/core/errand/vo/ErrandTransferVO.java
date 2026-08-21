package yunyu.jxforum.core.errand.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import yunyu.jxforum.core.payment.entity.PaymentTransfer;

/**
 * 转账结果视图：供前端判断是否需要拉起「确认收款」。
 * <p>当 {@code needUserConfirm=true} 时，前端必须用 {@code packageInfo} 调
 * {@code wx.requestMerchantTransfer} 拉起确认页，否则钱到不了账。
 */
@Data
@Schema(description = "跑腿转账结果")
public class ErrandTransferVO {

    @Schema(description = "转账单状态（accepted/processing/waiting_user_confirm/success/failed/cancelled）")
    private String status;

    @Schema(description = "是否需要收款人在小程序内确认收款")
    private boolean needUserConfirm;

    @Schema(description = "确认收款封装信息（needUserConfirm 时必填，透传给 wx.requestMerchantTransfer）")
    private String packageInfo;

    @Schema(description = "商户转账单号")
    private String outBillNo;

    @Schema(description = "微信转账单号")
    private String transferBillNo;

    @Schema(description = "失败原因")
    private String failReason;

    public static ErrandTransferVO of(PaymentTransfer t) {
        if (t == null) {
            return null;
        }
        ErrandTransferVO vo = new ErrandTransferVO();
        vo.setStatus(t.getStatus());
        vo.setNeedUserConfirm("waiting_user_confirm".equals(t.getStatus()));
        vo.setPackageInfo(t.getPackageInfo());
        vo.setOutBillNo(t.getOutBillNo());
        vo.setTransferBillNo(t.getTransferBillNo());
        vo.setFailReason(t.getFailReason());
        return vo;
    }
}
