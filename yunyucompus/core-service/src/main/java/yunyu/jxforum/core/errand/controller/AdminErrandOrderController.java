package yunyu.jxforum.core.errand.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.errand.dto.AdminErrandOrderQuery;
import yunyu.jxforum.core.errand.service.ErrandOrderService;
import yunyu.jxforum.core.errand.vo.ErrandOrderVO;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.auth.RequirePermission;

/**
 * 管理后台 —— 跑腿订单。网关映射：{@code /adminapi/errand/**} → {@code /api/admin/errand/**}。
 */
@Tag(name = "E02-后台/跑腿订单", description = "订单检索 / 取消")
@RestController
@RequestMapping("/api/admin/errand")
@RequiredArgsConstructor
public class AdminErrandOrderController {

    private final ErrandOrderService errandOrderService;

    @Operation(summary = "订单分页")
    @RequirePermission("errand:list")
    @GetMapping
    public R<PageResult<ErrandOrderVO>> page(@Valid AdminErrandOrderQuery query) {
        return R.ok(errandOrderService.adminPage(query));
    }

    @Operation(summary = "取消订单", description = "已支付订单自动通过 PaymentClient 发起退款")
    @RequirePermission("errand:handle")
    @DeleteMapping("/{orderId}")
    public R<Void> cancel(@CurrentUserId(required = false) Long adminId,
                          @PathVariable Long orderId,
                          @RequestParam(required = false) String reason) {
        errandOrderService.adminCancel(adminId, orderId, reason);
        return R.ok();
    }
}
