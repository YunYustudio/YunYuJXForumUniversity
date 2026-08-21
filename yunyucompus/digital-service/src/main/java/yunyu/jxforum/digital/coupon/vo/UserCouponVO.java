package yunyu.jxforum.digital.coupon.vo;

import lombok.Data;

import yunyu.jxforum.digital.coupon.entity.UserCoupon;

/**
 * 用户优惠券视图。
 */
@Data
public class UserCouponVO {

    private Long id;
    private Long userId;
    private Long templateId;
    private String status;
    private Long orderId;
    private Long receivedAt;
    private Long usedAt;
    private Long expiredAt;
    /** 关联模板信息（领取列表一并返回，减少二次查询）。 */
    private CouponTemplateVO template;

    public static UserCouponVO of(UserCoupon c) {
        if (c == null) {
            return null;
        }
        UserCouponVO vo = new UserCouponVO();
        vo.setId(c.getId());
        vo.setUserId(c.getUserId());
        vo.setTemplateId(c.getTemplateId());
        vo.setStatus(c.getStatus());
        vo.setOrderId(c.getOrderId());
        vo.setReceivedAt(c.getReceivedAt());
        vo.setUsedAt(c.getUsedAt());
        vo.setExpiredAt(c.getExpiredAt());
        return vo;
    }
}
