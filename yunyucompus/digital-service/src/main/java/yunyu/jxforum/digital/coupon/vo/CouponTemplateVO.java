package yunyu.jxforum.digital.coupon.vo;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import lombok.Data;

import yunyu.jxforum.digital.coupon.entity.CouponTemplate;

/**
 * 优惠券模板视图（用户端 / 管理端共用，字段裁剪）。
 */
@Data
public class CouponTemplateVO {

    private Long id;
    private String name;
    private String couponType;
    private Integer discountFen;
    private Integer discountPct;
    private Integer minOrderFen;
    private Integer maxDiscountFen;
    private Integer totalCount;
    private Integer claimedCount;
    private Integer usedCount;
    private Integer perUserLimit;
    private Integer pointsRequired;
    private String scope;
    private Long startTime;
    private Long endTime;
    private String status;
    private String description;
    /** 起止时间人类可读（ISO，Asia/Shanghai），便于前端直显。 */
    private String startTimeText;
    private String endTimeText;

    public static CouponTemplateVO of(CouponTemplate t) {
        if (t == null) {
            return null;
        }
        CouponTemplateVO vo = new CouponTemplateVO();
        vo.setId(t.getId());
        vo.setName(t.getName());
        vo.setCouponType(t.getCouponType());
        vo.setDiscountFen(t.getDiscountFen());
        vo.setDiscountPct(t.getDiscountPct());
        vo.setMinOrderFen(t.getMinOrderFen());
        vo.setMaxDiscountFen(t.getMaxDiscountFen());
        vo.setTotalCount(t.getTotalCount());
        vo.setClaimedCount(t.getClaimedCount());
        vo.setUsedCount(t.getUsedCount());
        vo.setPerUserLimit(t.getPerUserLimit());
        vo.setPointsRequired(t.getPointsRequired());
        vo.setScope(t.getScope());
        vo.setStartTime(t.getStartTime());
        vo.setEndTime(t.getEndTime());
        vo.setStatus(t.getStatus());
        vo.setDescription(t.getDescription());
        ZoneId z = ZoneId.of("Asia/Shanghai");
        if (t.getStartTime() != null) {
            vo.setStartTimeText(LocalDateTime.ofInstant(Instant.ofEpochMilli(t.getStartTime()), z).toString());
        }
        if (t.getEndTime() != null) {
            vo.setEndTimeText(LocalDateTime.ofInstant(Instant.ofEpochMilli(t.getEndTime()), z).toString());
        }
        return vo;
    }
}
