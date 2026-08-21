package yunyu.jxforum.digital.coupon.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.coupon.service.CouponService;
import yunyu.jxforum.digital.coupon.vo.CouponTemplateVO;
import yunyu.jxforum.digital.coupon.vo.UserCouponVO;
import yunyu.jxforum.digital.support.auth.CurrentUserId;

/**
 * 优惠券（用户端，小程序）。网关：{@code /wechatapi/coupon(s)/**} → {@code /api/coupon(s)/**}。
 */
@Tag(name = "P02-优惠券", description = "可领券列表 / 领券 / 我的券")
@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    @Operation(summary = "可领取的优惠券模板")
    @GetMapping
    public R<PageResult<CouponTemplateVO>> templates(@RequestParam(defaultValue = "1") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return R.ok(couponService.templates(page, size));
    }

    @Operation(summary = "领券")
    @PostMapping("/{templateId}/claim")
    public R<UserCouponVO> claim(@CurrentUserId Long userId,
                                  @PathVariable Long templateId) {
        return R.ok(couponService.claim(userId, templateId));
    }

    @Operation(summary = "我的优惠券")
    @GetMapping("/mine")
    public R<PageResult<UserCouponVO>> myCoupons(@CurrentUserId Long userId,
                                                 @RequestParam(required = false) String status,
                                                 @RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        return R.ok(couponService.myCoupons(userId, status, page, size));
    }
}
