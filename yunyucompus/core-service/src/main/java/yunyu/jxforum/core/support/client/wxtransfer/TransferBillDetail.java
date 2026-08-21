package yunyu.jxforum.core.support.client.wxtransfer;

import com.google.gson.annotations.SerializedName;

import lombok.Data;

/**
 * 新版商家转账「查询/回调」明细。
 *
 * <p>两处复用：
 * <ol>
 *   <li>{@code GET /v3/fund-app/mch-transfer/transfer-bills/out-bill-no/{out_bill_no}} 的应答</li>
 *   <li>转账结果回调解密后的 {@code resource} 明文</li>
 * </ol>
 * 两者字段结构一致，共用一个模型可避免两套解析逻辑漂移。
 */
@Data
public class TransferBillDetail {

    @SerializedName("mch_id")
    private String mchId;

    @SerializedName("out_bill_no")
    private String outBillNo;

    @SerializedName("transfer_bill_no")
    private String transferBillNo;

    @SerializedName("appid")
    private String appid;

    /** ACCEPTED / PROCESSING / WAIT_USER_CONFIRM / TRANSFERING / SUCCESS / FAIL / CANCELING / CANCELLED。 */
    @SerializedName("state")
    private String state;

    @SerializedName("transfer_amount")
    private Integer transferAmount;

    @SerializedName("transfer_remark")
    private String transferRemark;

    /** 失败原因（state=FAIL/CANCELLED 时有值）。 */
    @SerializedName("fail_reason")
    private String failReason;

    @SerializedName("openid")
    private String openid;

    @SerializedName("user_name")
    private String userName;

    @SerializedName("create_time")
    private String createTime;

    @SerializedName("update_time")
    private String updateTime;

    @SerializedName("package_info")
    private String packageInfo;
}
