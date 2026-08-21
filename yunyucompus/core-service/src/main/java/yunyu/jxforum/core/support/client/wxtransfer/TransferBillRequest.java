package yunyu.jxforum.core.support.client.wxtransfer;

import java.util.List;

import com.google.gson.annotations.SerializedName;

import lombok.Data;

/**
 * 新版商家转账到零钱请求体。
 * <p>接口：{@code POST /v3/fund-app/mch-transfer/transfer-bills}
 *
 * <p>官方 SDK 0.2.17 尚未生成该接口的模型，故在此手写；
 * 序列化仍走 SDK 内置的 Gson（{@code GsonUtil}），字段名用 {@link SerializedName} 显式对齐，
 * 避免依赖命名策略导致的下划线/驼峰错配。
 *
 * <p><b>字段为 null 时 Gson 默认不序列化</b>，正好满足微信"选填字段不传"的要求。
 */
@Data
public class TransferBillRequest {

    /** 小程序 appid，需与 openid 同主体。 */
    @SerializedName("appid")
    private String appid;

    /** 商户单号（≤32 位，仅数字/字母，全局唯一）。 */
    @SerializedName("out_bill_no")
    private String outBillNo;

    /** 转账场景 ID（如 1005 佣金报酬），需在商户平台开通。 */
    @SerializedName("transfer_scene_id")
    private String transferSceneId;

    /** 收款用户 openid。 */
    @SerializedName("openid")
    private String openid;

    /**
     * 收款用户姓名密文（RSA-OAEP，用微信平台证书公钥加密）。
     * <p>单笔 ≥2000 元时必填；填写时必须同时带 {@code Wechatpay-Serial} 头。
     */
    @SerializedName("user_name")
    private String userName;

    /** 转账金额（分）。 */
    @SerializedName("transfer_amount")
    private Integer transferAmount;

    /** 转账备注（≤32 字符，用户可见）。 */
    @SerializedName("transfer_remark")
    private String transferRemark;

    /** 异步回调地址（https）。 */
    @SerializedName("notify_url")
    private String notifyUrl;

    /** 用户收款感知描述（如"劳务报酬"），影响微信收款通知文案。 */
    @SerializedName("user_recv_perception")
    private String userRecvPerception;

    /** 转账场景报备信息（场景 1005 必填两项：岗位类型、报酬说明）。 */
    @SerializedName("transfer_scene_report_infos")
    private List<SceneReportInfo> transferSceneReportInfos;

    /** 场景报备条目。 */
    @Data
    public static class SceneReportInfo {

        @SerializedName("info_type")
        private String infoType;

        @SerializedName("info_content")
        private String infoContent;

        public static SceneReportInfo of(String type, String content) {
            SceneReportInfo info = new SceneReportInfo();
            info.setInfoType(type);
            info.setInfoContent(content);
            return info;
        }
    }
}
