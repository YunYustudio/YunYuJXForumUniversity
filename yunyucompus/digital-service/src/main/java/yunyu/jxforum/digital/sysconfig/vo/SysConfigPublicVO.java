package yunyu.jxforum.digital.sysconfig.vo;

import lombok.Data;

/**
 * 系统配置公开视图（用户端只读子集）。
 */
@Data
public class SysConfigPublicVO {

    private String storageType;
    private Boolean imageCompressEnabled;
    private Integer imageCompressQuality;
    private Boolean maintenanceStatus;
    private String maintenanceNotice;
    /** 小程序品牌名称（公开）。 */
    private String brandName;
    /** 小程序 Logo 图标地址（公开）。 */
    private String logoUrl;

    public static SysConfigPublicVO of(yunyu.jxforum.digital.sysconfig.entity.SysConfig c) {
        if (c == null) {
            return null;
        }
        SysConfigPublicVO vo = new SysConfigPublicVO();
        vo.setStorageType(c.getStorageType());
        vo.setImageCompressEnabled(c.getImageCompressEnabled());
        vo.setImageCompressQuality(c.getImageCompressQuality());
        vo.setMaintenanceStatus(c.getMaintenanceStatus());
        vo.setMaintenanceNotice(c.getMaintenanceNotice());
        vo.setBrandName(c.getBrandName());
        vo.setLogoUrl(c.getLogoUrl());
        return vo;
    }
}
