package yunyu.jxforum.digital.coupon.dto;

import jakarta.validation.constraints.NotNull;

import lombok.Data;

/**
 * 优惠券核销请求（内部，core → digital，跑腿置顶付费等场景）。
 */
@Data
public class CouponConsumeRequest {

    @NotNull
    private Long userCouponId;

    /** 关联业务单号（如跑腿订单 ID）。 */
    @NotNull
    private Long orderId;
}
