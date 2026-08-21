package yunyu.jxforum.digital.sysconfig.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 系统配置维护请求（管理后台）。
 * <p>密钥类字段可维护但不回显；非空值由服务层加密后落库。
 */
@Data
public class SysConfigUpdateRequest {

    @Size(max = 32, message = "存储类型过长")
    private String storageType;

    @Size(max = 255, message = "本地存储路径过长")
    private String localPath;

    @Size(max = 128, message = "COS Bucket 过长")
    private String cosBucket;

    @Size(max = 64, message = "COS Region 过长")
    private String cosRegion;

    @Size(max = 255, message = "COS 域名过长")
    private String cosDomain;

    @Size(max = 128, message = "COS SecretId 过长")
    private String cosSecretId;

    @Size(max = 256, message = "COS SecretKey 过长")
    private String cosSecretKey;

    @Size(max = 64, message = "小程序 AppID 过长")
    private String appId;

    @Size(max = 256, message = "小程序 AppSecret 过长")
    private String appSecret;

    @Size(max = 32, message = "微信支付商户号过长")
    private String payMchId;

    private String payPrivateKey;

    private String payPublicKey;

    @Size(max = 128, message = "证书序列号过长")
    private String payCertId;

    @Size(min = 32, max = 32, message = "APIv3 密钥必须为 32 个字符")
    private String payApiV3Key;

    @Size(max = 255, message = "支付回调基址过长")
    private String payNotifyUrl;

    @Size(max = 255, message = "退款回调地址过长")
    private String payRefundNotifyUrl;

    private Boolean imageCompressEnabled;

    @Min(value = 1, message = "压缩质量最小为 1")
    @Max(value = 100, message = "压缩质量最大为 100")
    private Integer imageCompressQuality;

    private Boolean errandCommissionEnabled;

    @Min(value = 0, message = "佣金比例最小为 0")
    @Max(value = 100, message = "佣金比例最大为 100")
    private Integer errandCommissionRate;

    private Boolean errandCouponWaiverEnabled;

    private Boolean ugcTextCheckEnabled;

    private Boolean ugcImageCheckEnabled;

    private Boolean maintenanceStatus;

    @Size(max = 255, message = "维护公告过长")
    private String maintenanceNotice;

    @Size(max = 128, message = "小程序品牌名称过长")
    private String brandName;

    @Size(max = 512, message = "小程序 Logo 地址过长")
    private String logoUrl;
}
