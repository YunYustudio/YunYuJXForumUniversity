package yunyu.jxforum.core.payment.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import yunyu.jxforum.core.payment.entity.PaymentTransfer;

/**
 * 转账单视图（脱敏）。
 * <p>仅暴露前端查询/确认收款所需字段，<b>不含</b>收款人 openid / 内部 userId 等隐私与内部标识，
 * 遵守架构 8.6.1「禁止直接把 entity 序列化出去」。
 */
@Data
@Schema(description = "转账单视图（脱敏）")
public class PaymentTransferVO {

    @Schema(description = "商户转账单号")
    private String outBillNo;

    @Schema(description = "内部转账流水号")
    private String transferNo;

    @Schema(description = "业务类型")
    private String businessType;

    @Schema(description = "业务ID")
    private Long businessId;

    @Schema(description = "金额(分)")
    private Integer amountFen;

    @Schema(description = "转账备注")
    private String remark;

    @Schema(description = "转账场景ID")
    private String sceneId;

    @Schema(description = "转账状态")
    private String status;

    @Schema(description = "微信转账单号")
    private String transferBillNo;

    @Schema(description = "确认收款封装信息")
    private String packageInfo;

    @Schema(description = "失败原因")
    private String failReason;

    @Schema(description = "成功时间(毫秒)")
    private Long successAt;

    public static PaymentTransferVO of(PaymentTransfer t) {
        if (t == null) {
            return null;
        }
        PaymentTransferVO vo = new PaymentTransferVO();
        vo.setOutBillNo(t.getOutBillNo());
        vo.setTransferNo(t.getTransferNo());
        vo.setBusinessType(t.getBusinessType());
        vo.setBusinessId(t.getBusinessId());
        vo.setAmountFen(t.getAmountFen());
        vo.setRemark(t.getRemark());
        vo.setSceneId(t.getSceneId());
        vo.setStatus(t.getStatus());
        vo.setTransferBillNo(t.getTransferBillNo());
        vo.setPackageInfo(t.getPackageInfo());
        vo.setFailReason(t.getFailReason());
        vo.setSuccessAt(t.getSuccessAt());
        return vo;
    }
}
