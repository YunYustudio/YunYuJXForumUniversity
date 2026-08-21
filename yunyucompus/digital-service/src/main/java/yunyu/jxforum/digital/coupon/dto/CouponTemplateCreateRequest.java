package yunyu.jxforum.digital.coupon.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.Data;

/**
 * 优惠券模板创建请求（管理后台）。
 */
@Data
public class CouponTemplateCreateRequest {

    @NotBlank
    private String name;

    @NotBlank
    private String couponType;

    private Integer discountFen;

    private Integer discountPct;

    private Integer minOrderFen = 0;

    private Integer maxDiscountFen;

    private Integer totalCount = 0;

    private Integer perUserLimit = 1;

    private Integer pointsRequired = 100;

    private String scope = "errand";

    private Long startTime;

    private Long endTime;

    private String description;
}
