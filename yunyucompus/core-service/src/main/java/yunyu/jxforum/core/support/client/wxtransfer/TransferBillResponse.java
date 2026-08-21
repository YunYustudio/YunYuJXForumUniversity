package yunyu.jxforum.core.support.client.wxtransfer;

import com.google.gson.annotations.SerializedName;

import lombok.Data;

/**
 * 新版商家转账「发起」应答。
 *
 * <p>{@code state} 取值：
 * <ul>
 *   <li>{@code ACCEPTED} 已受理</li>
 *   <li>{@code PROCESSING} 转账中</li>
 *   <li>{@code WAIT_USER_CONFIRM} <b>待收款用户确认</b>——必须把 {@code packageInfo} 下发给前端</li>
 *   <li>{@code TRANSFERING} 转账结果待确认</li>
 *   <li>{@code SUCCESS} / {@code FAIL} / {@code CANCELING} / {@code CANCELLED}</li>
 * </ul>
 */
@Data
public class TransferBillResponse {

    @SerializedName("out_bill_no")
    private String outBillNo;

    @SerializedName("transfer_bill_no")
    private String transferBillNo;

    @SerializedName("create_time")
    private String createTime;

    @SerializedName("state")
    private String state;

    /** 跳转微信收款确认页所需的封装信息（前端 wx.requestMerchantTransfer 使用）。 */
    @SerializedName("package_info")
    private String packageInfo;
}
