package yunyu.jxforum.digital.points.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.coupon.service.CouponService;
import yunyu.jxforum.digital.coupon.vo.UserCouponVO;
import yunyu.jxforum.digital.points.dto.PointsExchangeRequest;
import yunyu.jxforum.digital.points.service.PointsService;
import yunyu.jxforum.digital.points.vo.PointsAccountVO;
import yunyu.jxforum.digital.points.vo.PointsRecordVO;
import yunyu.jxforum.digital.support.auth.CurrentUserId;

/**
 * 积分（用户端，小程序）。网关映射：{@code /wechatapi/points/**} → {@code /api/points/**}。
 */
@Tag(name = "P01-积分", description = "积分账户 / 明细")
@RestController
@RequestMapping("/api/points")
@RequiredArgsConstructor
public class PointsController {

    private final PointsService pointsService;
    private final CouponService couponService;

    @Operation(summary = "我的积分账户")
    @GetMapping("/account")
    public R<PointsAccountVO> account(@CurrentUserId Long userId) {
        return R.ok(pointsService.account(userId));
    }

    @Operation(summary = "积分明细")
    @GetMapping("/records")
    public R<PageResult<PointsRecordVO>> records(@CurrentUserId Long userId,
                                                  @RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return R.ok(pointsService.records(userId, page, size));
    }

    @Operation(summary = "积分兑换优惠券", description = "校验余额→冻结→发券→扣减，失败回滚")
    @PostMapping("/exchange")
    public R<UserCouponVO> exchange(@CurrentUserId Long userId, @Valid @RequestBody PointsExchangeRequest request) {
        return R.ok(couponService.exchange(userId, request.getTemplateId()));
    }
}
