package yunyu.jxforum.digital.sysconfig.vo;

import lombok.Data;

import yunyu.jxforum.digital.sysconfig.entity.SysConfig;

/**
 * 系统配置后台维护视图。敏感字段仅返回是否已配置，永不返回明文。
 */
@Data
public class SysConfigAdminVO {

    private String storageType;
    private String localPath;
    private String cosBucket;
    private String cosRegion;
    private String cosDomain;
    /** 是否已配置 COS SecretId（不回显明文，仅标记）。 */
    private Boolean cosSecretConfigured;
    private String appId;
    private Boolean appSecretConfigured;
    private String payMchId;
    private String payCertId;
    private String payNotifyUrl;
    private String payRefundNotifyUrl;
    private Boolean payPrivateKeyConfigured;
    private Boolean payPublicKeyConfigured;
    private Boolean payApiV3KeyConfigured;
    private Boolean imageCompressEnabled;
    private Integer imageCompressQuality;
    private Boolean errandCommissionEnabled;
    private Integer errandCommissionRate;
    private Boolean errandCouponWaiverEnabled;
    private Boolean ugcTextCheckEnabled;
    private Boolean ugcImageCheckEnabled;
    private Boolean maintenanceStatus;
    private String maintenanceNotice;
    /** 小程序品牌名称。 */
    private String brandName;
    /** 小程序 Logo 图标地址（图片 URL 或标识）。 */
    private String logoUrl;

    public static SysConfigAdminVO of(SysConfig c) {
        if (c == null) {
            return null;
        }
        SysConfigAdminVO vo = new SysConfigAdminVO();
        vo.setStorageType(c.getStorageType());
        vo.setLocalPath(c.getLocalPath());
        vo.setCosBucket(c.getCosBucket());
        vo.setCosRegion(c.getCosRegion());
        vo.setCosDomain(c.getCosDomain());
        vo.setCosSecretConfigured(org.springframework.util.StringUtils.hasText(c.getCosSecretId())
                && org.springframework.util.StringUtils.hasText(c.getCosSecretKey()));
        vo.setAppId(c.getAppId());
        vo.setAppSecretConfigured(org.springframework.util.StringUtils.hasText(c.getAppSecret()));
        vo.setPayMchId(c.getPayMchId());
        vo.setPayCertId(c.getPayCertId());
        vo.setPayNotifyUrl(c.getPayNotifyUrl());
        vo.setPayRefundNotifyUrl(c.getPayRefundNotifyUrl());
        vo.setPayPrivateKeyConfigured(org.springframework.util.StringUtils.hasText(c.getPayPrivateKey()));
        vo.setPayPublicKeyConfigured(org.springframework.util.StringUtils.hasText(c.getPayPublicKey()));
        vo.setPayApiV3KeyConfigured(org.springframework.util.StringUtils.hasText(c.getPayApiV3Key()));
        vo.setImageCompressEnabled(c.getImageCompressEnabled());
        vo.setImageCompressQuality(c.getImageCompressQuality());
        vo.setErrandCommissionEnabled(c.getErrandCommissionEnabled());
        vo.setErrandCommissionRate(c.getErrandCommissionRate());
        vo.setErrandCouponWaiverEnabled(c.getErrandCouponWaiverEnabled());
        vo.setUgcTextCheckEnabled(c.getUgcTextCheckEnabled());
        vo.setUgcImageCheckEnabled(c.getUgcImageCheckEnabled());
        vo.setMaintenanceStatus(c.getMaintenanceStatus());
        vo.setMaintenanceNotice(c.getMaintenanceNotice());
        vo.setBrandName(c.getBrandName());
        vo.setLogoUrl(c.getLogoUrl());
        return vo;
    }
}
