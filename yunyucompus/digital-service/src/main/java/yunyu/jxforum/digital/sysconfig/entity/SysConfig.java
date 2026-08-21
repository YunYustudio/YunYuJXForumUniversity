package yunyu.jxforum.digital.sysconfig.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 系统配置（单例一行，id=1）。
 * <p>密钥类字段使用 AES-256-GCM 密文落库，管理端永不回显明文。
 */
@Getter
@Setter
@TableName("sysAll_config")
public class SysConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String storageType;
    private String localPath;
    private String cosSecretId;
    private String cosSecretKey;
    private String cosBucket;
    private String cosRegion;
    private String cosDomain;

    private Boolean imageCompressEnabled;
    private Integer imageCompressQuality;

    private String appId;
    private String appSecret;

    private String payMchId;
    private String payPrivateKey;
    private String payPublicKey;
    private String payCertId;
    private String payApiV3Key;
    private String payNotifyUrl;
    private String payRefundNotifyUrl;

    /** 跑腿平台手续费开关（1开/0关）。 */
    private Boolean errandCommissionEnabled;

    /** 跑腿平台手续费率（百分比，下单时按价格比例收取）。 */
    private Integer errandCommissionRate;

    /** 跑腿优惠券免手续费开关（1开/0关，默认关，防任意 couponId 绕过平台手续费）。 */
    private Boolean errandCouponWaiverEnabled;

    /** 内容安全：文本检测开关（1开/0关，默认开）。 */
    private Boolean ugcTextCheckEnabled;

    /** 内容安全：图片检测开关（1开/0关，默认开）。 */
    private Boolean ugcImageCheckEnabled;

    private Boolean maintenanceStatus;
    private String maintenanceNotice;

    /** 小程序品牌名称。 */
    private String brandName;

    /** 小程序 Logo 图标地址（图片 URL 或标识）。 */
    private String logoUrl;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;
    private Long deletedAt;
}
