package yunyu.jxforum.digital.coupon.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.admin.log.OperationLog;
import yunyu.jxforum.digital.coupon.dto.CouponTemplateCreateRequest;
import yunyu.jxforum.digital.coupon.dto.CouponTemplateUpdateRequest;
import yunyu.jxforum.digital.coupon.service.CouponService;
import yunyu.jxforum.digital.coupon.vo.CouponTemplateVO;
import yunyu.jxforum.digital.support.auth.RequirePermission;

/**
 * 优惠券模板管理（管理后台）。网关：{@code /adminapi/coupon-template/**} → {@code /api/admin/coupon-template/**}。
 */
@Tag(name = "A02-优惠券管理", description = "优惠券模板 CRUD")
@RestController
@RequestMapping("/api/admin/coupon-template")
@Validated
@RequiredArgsConstructor
public class AdminCouponController {

    private final CouponService couponService;

    @Operation(summary = "模板列表")
    @RequirePermission("coupon:list")
    @GetMapping
    public R<PageResult<CouponTemplateVO>> page(@RequestParam(defaultValue = "1") @Min(1) int page,
                                                @RequestParam(defaultValue = "20") @Min(1) int size) {
        return R.ok(couponService.adminPage(page, size));
    }

    @Operation(summary = "新建模板")
    @OperationLog(module = "coupon", action = "create", value = "新建优惠券模板")
    @RequirePermission("coupon:edit")
    @PostMapping
    public R<CouponTemplateVO> create(@Valid @RequestBody CouponTemplateCreateRequest request) {
        return R.ok(couponService.create(request));
    }

    @Operation(summary = "编辑模板")
    @OperationLog(module = "coupon", action = "update", value = "编辑优惠券模板")
    @RequirePermission("coupon:edit")
    @PutMapping("/{id}")
    public R<CouponTemplateVO> update(@PathVariable Long id,
                                      @Valid @RequestBody CouponTemplateUpdateRequest request) {
        return R.ok(couponService.update(id, request));
    }

    @Operation(summary = "删除模板（软删）")
    @OperationLog(module = "coupon", action = "delete", value = "删除优惠券模板")
    @RequirePermission("coupon:edit")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        couponService.remove(id);
        return R.ok();
    }
}
