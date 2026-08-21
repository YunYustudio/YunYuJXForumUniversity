package yunyu.jxforum.core.errand.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.errand.dto.ErrandCancelRequest;
import yunyu.jxforum.core.errand.dto.ErrandDeliverRequest;
import yunyu.jxforum.core.errand.dto.ErrandOrderCreateRequest;
import yunyu.jxforum.core.errand.dto.ErrandOrderQuery;
import yunyu.jxforum.core.errand.service.ErrandOrderService;
import yunyu.jxforum.core.errand.vo.ErrandOrderPayVO;
import yunyu.jxforum.core.errand.vo.ErrandOrderVO;
import yunyu.jxforum.core.errand.vo.ErrandTransferVO;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.idempotent.Idempotent;

/**
 * 跑腿订单（C 端）。网关映射：{@code /wechatapi/errand/**} → {@code /api/errand/**}。
 * <p>支付/转账/退款通过 {@code PaymentClient} 抽象，dev 环境 mock 模式模拟成功，prod 接入微信支付 V3 API。
 */
@Tag(name = "E01-跑腿订单", description = "发布/支付/接单/开始/送达/确认转账/取消退款/大厅/我的")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ErrandOrderController {

    private final ErrandOrderService errandOrderService;

    @Operation(summary = "发布订单")
    @Idempotent(biz = "errand-create")
    @PostMapping("/errand/order")
    public R<ErrandOrderVO> create(@CurrentUserId Long userId,
                                   @Valid @RequestBody ErrandOrderCreateRequest request) {
        return R.ok(errandOrderService.create(userId, request));
    }

    @Operation(summary = "支付", description = "通过支付中心发起 JSAPI 支付，返回微信调起支付参数（real 模式由微信回调驱动业务推进）")
    @PostMapping("/errand/order/{orderId}/pay")
    public R<ErrandOrderPayVO> pay(@CurrentUserId Long userId, @PathVariable Long orderId) {
        return R.ok(errandOrderService.pay(userId, orderId));
    }

    @Operation(summary = "接单", description = "校验跑腿员校园认证 + 校区匹配 + 防重复接单")
    @PostMapping("/errand/order/{orderId}/accept")
    public R<ErrandOrderVO> accept(@CurrentUserId Long userId, @PathVariable Long orderId) {
        return R.ok(errandOrderService.accept(userId, orderId));
    }

    @Operation(summary = "开始执行", description = "accepted → in_progress，跑腿员开始跑腿")
    @PostMapping("/errand/order/{orderId}/start")
    public R<ErrandOrderVO> start(@CurrentUserId Long userId, @PathVariable Long orderId) {
        return R.ok(errandOrderService.start(userId, orderId));
    }

    @Operation(summary = "订单详情", description = "含发布人/接单人摘要、归属标记、内嵌评价；相关双方可读")
    @GetMapping("/errand/order/{orderId}")
    public R<ErrandOrderVO> detail(@CurrentUserId(required = false) Long userId, @PathVariable Long orderId) {
        return R.ok(errandOrderService.detail(orderId, userId));
    }

    @Operation(summary = "提交完成凭证")
    @PostMapping("/errand/order/{orderId}/deliver")
    public R<ErrandOrderVO> deliver(@CurrentUserId Long userId, @PathVariable Long orderId,
                                    @RequestBody(required = false) ErrandDeliverRequest request) {
        return R.ok(errandOrderService.deliver(userId, orderId, request == null ? new ErrandDeliverRequest() : request));
    }

    @Operation(summary = "确认收货", description = "waiting_confirm → transfer_processing，通过支付中心发起商家转账；返回转账状态与确认收款 package_info")
    @PostMapping("/errand/order/{orderId}/confirm")
    public R<ErrandTransferVO> confirm(@CurrentUserId Long userId, @PathVariable Long orderId) {
        return R.ok(errandOrderService.confirm(userId, orderId));
    }

    @Operation(summary = "取消订单")
    @PostMapping("/errand/order/{orderId}/cancel")
    public R<Void> cancel(@CurrentUserId Long userId, @PathVariable Long orderId,
                          @RequestBody(required = false) ErrandCancelRequest request) {
        errandOrderService.cancel(userId, orderId, request == null ? new ErrandCancelRequest() : request);
        return R.ok();
    }

    @Operation(summary = "跑腿大厅（待接单）")
    @GetMapping("/errand/feed")
    public R<PageResult<ErrandOrderVO>> feed(@CurrentUserId(required = false) Long userId, ErrandOrderQuery query) {
        return R.ok(errandOrderService.feed(query, userId));
    }

    @Operation(summary = "我的订单", description = "role=publisher|runner")
    @GetMapping("/errand/my")
    public R<PageResult<ErrandOrderVO>> my(@CurrentUserId Long userId,
                                          @RequestParam(required = false) String role,
                                          PageQuery query) {
        return R.ok(errandOrderService.myOrders(userId, role, query));
    }
}
