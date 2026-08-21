package yunyu.jxforum.digital.coupon.dto;

import lombok.Data;

/**
 * 优惠券模板更新请求（管理后台，全字段可选）。
 */
@Data
public class CouponTemplateUpdateRequest {

    private String name;

    private String couponType;

    private Integer discountFen;

    private Integer discountPct;

    private Integer minOrderFen;

    private Integer maxDiscountFen;

    private Integer totalCount;

    private Integer perUserLimit;

    private Integer pointsRequired;

    private String scope;

    private Long startTime;

    private Long endTime;

    private String status;

    private String description;
}
