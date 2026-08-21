package yunyu.jxforum.core.support.controller;

import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import com.wechat.pay.java.core.notification.NotificationParser;
import com.wechat.pay.java.core.notification.RequestParam;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.payment.service.PaymentService;
import yunyu.jxforum.core.support.client.WechatPayConfig;
import yunyu.jxforum.core.support.client.WxPayProperties;

/**
 * 微信支付异步通知回调（real 模式使用）。
 *
 * <p>微信支付服务器直接回调此端点（公网可达），<b>不走 JWT 鉴权</b>，改由微信签名校验保证合法性。
 * 网关映射：{@code /wechatapi/payment/notify/**} → {@code /api/payment/notify/**}（已在网关与
 * {@code CoreWebMvcConfig} 中放行，避免被 {@code AuthInterceptor} 拦截返回 401）。
 *
 * <p><b>安全策略（fail-closed）</b>：
 * <ul>
 *   <li>5 分钟防重放窗口：{@code Wechatpay-Timestamp} 与服务器时间偏差过大直接拒绝；</li>
 *   <li>用官方 SDK {@link NotificationParser} 完成"验签 + AES-256-GCM 解密 + 反序列化"，
 *       验签失败抛 401（微信会按退避策略重投），绝不信任未经验证的报文；</li>
 *   <li>解密后只取 {@code out_trade_no / transaction_id / out_refund_no / out_bill_no}，
 *       其余资金字段一律以支付中心<b>主动查单</b>结果为准，杜绝"报文自证已支付"的伪造风险。</li>
 * </ul>
 *
 * <p>mock 模式下回调不会触发（支付/转账/退款均为同步或异步本地落库），控制器直接返回成功。
 *
 * @author 蕴宇数字智创工作室
 */
@Slf4j
@Tag(name = "P01-支付回调", description = "微信支付异步通知（real 模式）")
@RestController
@RequestMapping("/api/payment/notify")
@RequiredArgsConstructor
public class PaymentCallbackController {

    private final PaymentService paymentService;
    private final WechatPayConfig wechatPayConfig;
    private final WxPayProperties wxPayProperties;

    private static final Gson GSON = new Gson();
    private static final String HEADER_SIGNATURE = "Wechatpay-Signature";
    private static final String HEADER_SERIAL = "Wechatpay-Serial";
    private static final String HEADER_NONCE = "Wechatpay-Nonce";
    private static final String HEADER_TIMESTAMP = "Wechatpay-Timestamp";
    /** 防重放窗口：5 分钟。 */
    private static final long REPLAY_WINDOW_MILLIS = 5L * 60 * 1000;

    @Operation(summary = "支付通知", description = "微信支付成功后回调，确认支付完成")
    @PostMapping("/pay")
    public R<Void> onPayNotify(@RequestBody String body,
                               @RequestHeader(value = HEADER_SIGNATURE, required = false) String signature,
                               @RequestHeader(value = HEADER_SERIAL, required = false) String serial,
                               @RequestHeader(value = HEADER_NONCE, required = false) String nonce,
                               @RequestHeader(value = HEADER_TIMESTAMP, required = false) String timestamp) {
        log.info("[PAY-NOTIFY] 收到支付通知");
        Map<String, Object> data = decrypt(body, signature, serial, nonce, timestamp);
        String outTradeNo = str(data, "out_trade_no");
        String transactionId = str(data, "transaction_id");
        paymentService.handlePaySuccess(outTradeNo, transactionId);
        return R.ok();
    }

    @Operation(summary = "退款通知", description = "微信退款成功后回调，确认退款完成")
    @PostMapping("/refund")
    public R<Void> onRefundNotify(@RequestBody String body,
                                   @RequestHeader(value = HEADER_SIGNATURE, required = false) String signature,
                                   @RequestHeader(value = HEADER_SERIAL, required = false) String serial,
                                   @RequestHeader(value = HEADER_NONCE, required = false) String nonce,
                                   @RequestHeader(value = HEADER_TIMESTAMP, required = false) String timestamp) {
        log.info("[PAY-NOTIFY] 收到退款通知");
        Map<String, Object> data = decrypt(body, signature, serial, nonce, timestamp);
        String outRefundNo = str(data, "out_refund_no");
        // 真实模式解析微信真实 refund_status 推进（解除单点依赖对账任务）；mock 走本地重放
        if (wxPayProperties.isMockEnabled()) {
            paymentService.handleRefundResult(outRefundNo);
        } else {
            paymentService.handleRefundResult(outRefundNo, str(data, "refund_status"));
        }
        return R.ok();
    }

    @Operation(summary = "转账通知", description = "微信商家转账成功后回调，确认转账完成")
    @PostMapping("/transfer")
    public R<Void> onTransferNotify(@RequestBody String body,
                                     @RequestHeader(value = HEADER_SIGNATURE, required = false) String signature,
                                     @RequestHeader(value = HEADER_SERIAL, required = false) String serial,
                                     @RequestHeader(value = HEADER_NONCE, required = false) String nonce,
                                     @RequestHeader(value = HEADER_TIMESTAMP, required = false) String timestamp) {
        log.info("[PAY-NOTIFY] 收到转账通知");
        Map<String, Object> data = decrypt(body, signature, serial, nonce, timestamp);
        String outBillNo = str(data, "out_bill_no");
        // 真实模式解析微信真实 state 推进（解除单点依赖对账任务）；mock 走本地重放
        if (wxPayProperties.isMockEnabled()) {
            paymentService.handleTransferResult(outBillNo);
        } else {
            paymentService.handleTransferResult(outBillNo, str(data, "state"),
                    str(data, "transfer_bill_no"), str(data, "package_info"), str(data, "fail_reason"));
        }
        return R.ok();
    }

    /**
     * 验签 + 解密 + 反序列化（fail-closed）。
     *
     * @return 解密后的业务报文（Map）
     * @throws ResponseStatusException 验签/解密失败或重放 → 401/500，微信将重投
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> decrypt(String body, String signature, String serial,
                                        String nonce, String timestamp) {
        if (wxPayProperties.isMockEnabled()) {
            // 仅联调 mock 放行，交由支付中心按本地台账处理
            log.warn("[PAY-NOTIFY] mock 模式收到回调，按本地台账处理 bodyLen={}", body != null ? body.length() : 0);
            try {
                return GSON.fromJson(body, LinkedHashMap.class);
            } catch (Exception e) {
                return Map.of();
            }
        }
        // 真实模式：凭证未就绪（私钥/证书配错或服务刚启动网络未通）直接拒绝，
        // 绝不信任何未验签报文，否则伪造通知可免单
        if (!wechatPayConfig.isReady()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "支付凭证未就绪，拒绝回调");
        }
        // 1) 防重放
        long ts;
        try {
            ts = Long.parseLong(timestamp);
        } catch (NumberFormatException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "回调时间戳非法");
        }
        long diff = Math.abs(System.currentTimeMillis() - ts * 1000L);
        if (diff > REPLAY_WINDOW_MILLIS) {
            log.error("[PAY-NOTIFY] 回调时间戳超出防重放窗口 diff={}ms", diff);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "回调已过期（防重放）");
        }
        // 2) 验签 + 解密（官方 SDK）
        if (!StringUtils.hasText(signature) || !StringUtils.hasText(serial)
                || !StringUtils.hasText(nonce) || !StringUtils.hasText(timestamp)) {
            log.error("[PAY-NOTIFY] 回调缺少微信签名头，疑似伪造请求");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "支付回调验签失败");
        }
        try {
            RequestParam requestParam = new RequestParam.Builder()
                    .serialNumber(serial)
                    .nonce(nonce)
                    .signature(signature)
                    .timestamp(timestamp)
                    .body(body)
                    .build();
            NotificationParser parser = wechatPayConfig.getNotificationParser();
            // parse 内部先验签（RSA-SHA256，用平台证书）再 AES-256-GCM 解密，一步到位
            return parser.parse(requestParam, LinkedHashMap.class);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception e) {
            log.error("[PAY-NOTIFY] 回调验签/解密失败（拒绝处理，微信将重投）", e);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "支付回调验签/解密失败");
        }
    }

    @SuppressWarnings("unchecked")
    private static String str(Map<String, Object> data, String key) {
        if (data == null) {
            return null;
        }
        Object v = data.get(key);
        return v != null ? v.toString() : null;
    }
}
