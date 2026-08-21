package yunyu.jxforum.core.payment.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.errand.vo.ErrandTransferVO;
import yunyu.jxforum.core.payment.constant.PaymentConstants;
import yunyu.jxforum.core.payment.entity.PaymentTransfer;
import yunyu.jxforum.core.payment.service.PaymentService;
import yunyu.jxforum.core.payment.vo.PaymentOrderVO;
import yunyu.jxforum.core.payment.vo.PaymentTransferVO;

/**
 * 支付中心查询接口（供前端轮询 / 确认收款）。
 *
 * <p>不涉及资金变动，仅读取台账与按需触发"微信查单对账"。
 *
 * @author 蕴宇数字智创工作室
 */
@Slf4j
@Tag(name = "P02-支付查询", description = "支付结果轮询 / 转账确认收款 package_info 获取")
@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class PaymentQueryController {

    private final PaymentService paymentService;

    @Operation(summary = "支付结果同步查询", description = "前端 wx.requestPayment 成功后主动来查；real 模式按微信查单推进台账")
    @GetMapping("/sync")
    public R<PaymentOrderVO> sync(@RequestParam String outTradeNo) {
        return R.ok(PaymentOrderVO.of(paymentService.syncPayment(outTradeNo)));
    }

    @Operation(summary = "最新转账单查询", description = "返回转账状态与确认收款 package_info（needUserConfirm 时供前端调 wx.requestMerchantTransfer）")
    @GetMapping("/transfer/latest")
    public R<PaymentTransferVO> latestTransfer(@RequestParam String businessType,
                                               @RequestParam Long businessId) {
        return R.ok(PaymentTransferVO.of(paymentService.latestTransfer(businessType, businessId)));
    }

    @Operation(summary = "跑腿订单转账确认信息", description = "取跑腿订单最新转账单的确认收款参数")
    @GetMapping("/errand/transfer")
    public R<ErrandTransferVO> errandTransfer(@RequestParam Long orderId) {
        PaymentTransfer t = paymentService.latestTransfer(PaymentConstants.BIZ_ERRAND, orderId);
        return R.ok(ErrandTransferVO.of(t));
    }
}
