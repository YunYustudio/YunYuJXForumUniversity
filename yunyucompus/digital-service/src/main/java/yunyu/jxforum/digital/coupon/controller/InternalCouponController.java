package yunyu.jxforum.digital.coupon.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.coupon.dto.CouponConsumeRequest;
import yunyu.jxforum.digital.coupon.service.CouponService;

/**
 * 优惠券内部端点（core → digital，跑腿置顶付费核销等）。
 * <p>路径 {@code /api/internal/coupon/**} 由网关拦截公网直达；digital 侧 {@code AdminAuthInterceptor} 校验 {@code X-Internal-Token}。
 */
@Slf4j
@Tag(name = "P0-内部-优惠券", description = "core → digital 优惠券核销")
@RestController
@RequestMapping("/api/internal/coupon")
@RequiredArgsConstructor
public class InternalCouponController {

    private final CouponService couponService;

    @Operation(summary = "核销优惠券（内部）")
    @PostMapping("/consume")
    public R<Void> consume(@Valid @RequestBody CouponConsumeRequest request) {
        couponService.consume(request.getUserCouponId(), request.getOrderId());
        return R.ok();
    }
}
