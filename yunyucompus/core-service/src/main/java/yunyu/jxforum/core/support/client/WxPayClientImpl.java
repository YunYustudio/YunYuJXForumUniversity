package yunyu.jxforum.core.support.client;

import com.google.gson.Gson;
import com.wechat.pay.java.core.exception.HttpException;
import com.wechat.pay.java.core.exception.MalformedMessageException;
import com.wechat.pay.java.core.exception.ServiceException;
import com.wechat.pay.java.core.exception.ValidationException;
import com.wechat.pay.java.core.http.HttpClient;
import com.wechat.pay.java.core.http.HttpHeaders;
import com.wechat.pay.java.core.http.HttpMethod;
import com.wechat.pay.java.core.http.HttpRequest;
import com.wechat.pay.java.core.http.HttpResponse;
import com.wechat.pay.java.core.http.JsonRequestBody;
import com.wechat.pay.java.core.http.MediaType;
import com.wechat.pay.java.service.payments.jsapi.JsapiServiceExtension;
import com.wechat.pay.java.service.payments.jsapi.model.Amount;
import com.wechat.pay.java.service.payments.jsapi.model.CloseOrderRequest;
import com.wechat.pay.java.service.payments.jsapi.model.Payer;
import com.wechat.pay.java.service.payments.jsapi.model.PrepayRequest;
import com.wechat.pay.java.service.payments.jsapi.model.QueryOrderByOutTradeNoRequest;
import com.wechat.pay.java.service.refund.RefundService;
import com.wechat.pay.java.service.refund.model.AmountReq;
import com.wechat.pay.java.service.refund.model.CreateRequest;
import com.wechat.pay.java.service.refund.model.QueryByOutRefundNoRequest;
import com.wechat.pay.java.service.refund.model.Refund;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.support.client.wxtransfer.TransferBillDetail;
import yunyu.jxforum.core.support.client.wxtransfer.TransferBillRequest;
import yunyu.jxforum.core.support.client.wxtransfer.TransferBillResponse;

/**
 * 微信支付 V3 通道实现（{@code wechatpay-java} 官方 SDK）。
 *
 * <p>职责边界：<b>只调微信 API，不碰业务状态、不写库</b>。所有"是否受理成功/要不要轮询"
 * 的判断交给支付中心（{@code PaymentService}），本类对调用方只暴露"结果对象 + 异常"。
 *
 * <p>关键设计：
 * <ul>
 *   <li>支付/退款走 SDK 生成的 {@link JsapiServiceExtension}/{@link RefundService}，自动签名 + 应答验签</li>
 *   <li>新版商家转账（transfer-bills）SDK 未覆盖，复用 SDK 的 {@link HttpClient}（同样自动签名+验签），
 *       仅手写请求体模型（{@code wxtransfer} 包）</li>
 *   <li>任何接口失败都抛 {@link BizException}，<b>绝不返回"假成功"</b>；
 *        "受理成功但结果未知"用结果对象的 {@code state} 表达</li>
 *   <li>查询接口对"订单不存在"返回 {@code null}（而非抛错），便于支付中心区分"未支付"与"异常"</li>
 * </ul>
 *
 * @author 蕴宇数字智创工作室
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WxPayClientImpl implements PaymentClient {

    private static final String TRADE_BASE = "https://api.mch.weixin.qq.com/v3/pay/transactions";
    private static final String REFUND_BASE = "https://api.mch.weixin.qq.com/v3/refund/domestic/refunds";
    private static final String TRANSFER_BASE = "https://api.mch.weixin.qq.com/v3/fund-app/mch-transfer/transfer-bills";
    private static final String TRANSFER_QUERY_BY_OUT = TRANSFER_BASE + "/out-bill-no/";
    private static final String TRANSFER_CANCEL = TRANSFER_BASE + "/%s/cancel";

    /** 该金额阈值之上，微信强制要求上报收款人姓名（加密）。 */
    private static final int NAME_REQUIRED_AMOUNT_FEN = 2000_00;

    private final WxPayProperties properties;
    private final WechatPayConfig payConfig;
    private final Gson gson = new Gson();

    @PostConstruct
    void warnIfMisconfigured() {
        if (properties.isMockEnabled()) {
            log.warn("[WX-PAY] mock 支付已开启（yunyu.wx-pay.mock-enabled=true），【不会】调用微信支付 API，仅限开发/联调");
        } else if (!payConfig.isReady()) {
            log.error("[WX-PAY] mock 已关闭但微信支付 SDK 未就绪（检查商户号/序列号/私钥/APIv3 密钥/出网策略），真实资金链路不可用");
        }
    }

    @Override
    public boolean realMode() {
        return !properties.isMockEnabled() && payConfig.isReady();
    }

    /* ==================== 支付 ==================== */

    @Override
    public PrepayResult prepay(PrepayCommand command) {
        validateOutTradeNo(command.outTradeNo());
        if (command.amountFen() <= 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "支付金额必须大于 0");
        }
        if (!StringUtils.hasText(command.openid())) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "支付者 openid 不能为空");
        }

        if (properties.isMockEnabled()) {
            if (!properties.isMockPayAutoSuccess()) {
                // 模拟"未支付"：返回可拉起支付的参数，由前端走 wx.requestPayment 后再驱动
                log.info("[WX-PAY][mock] 预下单（不自动成功）outTradeNo={}", command.outTradeNo());
                return new PrepayResult("mock-prepay-" + command.outTradeNo(), properties.getAppid(),
                        String.valueOf(System.currentTimeMillis() / 1000), "nonce-" + command.outTradeNo(),
                        "prepay_id=mock", "RSA", "mocksign");
            }
            // 默认 mock 自动成功：返回可被支付中心识别为"已支付"的预下单参数
            log.info("[WX-PAY][mock] 预下单成功 outTradeNo={} amountFen={}", command.outTradeNo(), command.amountFen());
            return new PrepayResult("mock-prepay-" + command.outTradeNo(), properties.getAppid(),
                    String.valueOf(System.currentTimeMillis() / 1000), "nonce-" + command.outTradeNo(),
                    "prepay_id=mock", "RSA", "mocksign");
        }
        assertReal();

        PrepayRequest req = new PrepayRequest();
        req.setAppid(properties.getAppid());
        req.setMchid(properties.getMchId());
        req.setDescription(truncate(command.description(), 127));
        req.setOutTradeNo(command.outTradeNo());
        if (command.expireAt() != null) {
            req.setTimeExpire(formatWxTime(command.expireAt()));
        }
        req.setAttach(command.attach());
        req.setNotifyUrl(payConfig.payNotifyUrl());
        Amount amount = new Amount();
        amount.setTotal(command.amountFen());
        amount.setCurrency("CNY");
        req.setAmount(amount);
        Payer payer = new Payer();
        payer.setOpenid(command.openid());
        req.setPayer(payer);

        try {
            // prepayWithRequestPayment 一次性返回前端调起支付所需的 paySign 等全部参数
            var resp = payConfig.getJsapiService().prepayWithRequestPayment(req);
            return new PrepayResult(resp.getPackageVal() != null && resp.getPackageVal().startsWith("prepay_id=")
                            ? resp.getPackageVal().substring("prepay_id=".length()) : resp.getPackageVal(),
                    resp.getAppId(), resp.getTimeStamp(), resp.getNonceStr(),
                    resp.getPackageVal(), resp.getSignType(), resp.getPaySign());
        } catch (Exception e) {
            throw wrap("统一下单", command.outTradeNo(), e);
        }
    }

    @Override
    public TradeQueryResult queryTrade(String outTradeNo) {
        if (properties.isMockEnabled()) {
            return null; // mock 无微信侧记录
        }
        assertReal();
        try {
            QueryOrderByOutTradeNoRequest q = new QueryOrderByOutTradeNoRequest();
            q.setOutTradeNo(outTradeNo);
            q.setMchid(properties.getMchId());
            var t = payConfig.getJsapiService().queryOrderByOutTradeNo(q);
            Integer total = t.getAmount() != null ? t.getAmount().getTotal() : null;
            Integer payerTotal = t.getAmount() != null ? t.getAmount().getPayerTotal() : null;
            return new TradeQueryResult(t.getTradeState() != null ? t.getTradeState().name() : null,
                    t.getTradeStateDesc(), t.getTransactionId(), total, payerTotal,
                    t.getSuccessTime(), t.getAttach());
        } catch (Exception e) {
            if (isOrderNotExist(e)) {
                return null; // 微信侧无此单（未支付/已关单），区分于异常
            }
            throw wrap("查询支付单", outTradeNo, e);
        }
    }

    @Override
    public void closeTrade(String outTradeNo) {
        if (properties.isMockEnabled()) {
            return;
        }
        assertReal();
        try {
            CloseOrderRequest req = new CloseOrderRequest();
            req.setOutTradeNo(outTradeNo);
            req.setMchid(properties.getMchId());
            payConfig.getJsapiService().closeOrder(req);
            log.info("[WX-PAY] 关闭订单成功 outTradeNo={}", outTradeNo);
        } catch (Exception e) {
            if (isOrderNotExist(e)) {
                log.warn("[WX-PAY] 关闭订单时微信侧已无此单 outTradeNo={}", outTradeNo);
                return;
            }
            throw wrap("关闭订单", outTradeNo, e);
        }
    }

    /* ==================== 退款 ==================== */

    @Override
    public RefundResult refund(RefundCommand command) {
        validateOutTradeNo(command.outTradeNo());
        if (command.refundFen() <= 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "退款金额必须大于 0");
        }
        if (properties.isMockEnabled()) {
            log.info("[WX-PAY][mock] 退款受理成功 outTradeNo={} outRefundNo={} refundFen={}",
                    command.outTradeNo(), command.outRefundNo(), command.refundFen());
            return new RefundResult("mock-refund-" + command.outRefundNo(), "SUCCESS", command.refundFen(), null);
        }
        assertReal();

        CreateRequest req = new CreateRequest();
        req.setOutTradeNo(command.outTradeNo());
        req.setOutRefundNo(command.outRefundNo());
        req.setReason(truncate(command.reason(), 80));
        req.setNotifyUrl(payConfig.refundNotifyUrl());
        AmountReq amount = new AmountReq();
        amount.setRefund((long) command.refundFen());
        amount.setTotal((long) command.totalFen());
        amount.setCurrency("CNY");
        req.setAmount(amount);

        try {
            Refund r = payConfig.getRefundService().create(req);
            return new RefundResult(r.getRefundId(), r.getStatus() != null ? r.getStatus().name() : null,
                    r.getAmount() != null && r.getAmount().getRefund() != null
                            ? r.getAmount().getRefund().intValue() : command.refundFen(),
                    r.getSuccessTime());
        } catch (Exception e) {
            throw wrap("申请退款", command.outTradeNo(), e);
        }
    }

    @Override
    public RefundQueryResult queryRefund(String outRefundNo) {
        if (properties.isMockEnabled()) {
            return null;
        }
        assertReal();
        try {
            QueryByOutRefundNoRequest q = new QueryByOutRefundNoRequest();
            q.setOutRefundNo(outRefundNo);
            Refund r = payConfig.getRefundService().queryByOutRefundNo(q);
            return new RefundQueryResult(r.getRefundId(), r.getStatus() != null ? r.getStatus().name() : null,
                    r.getAmount() != null && r.getAmount().getRefund() != null
                            ? r.getAmount().getRefund().intValue() : null,
                    r.getSuccessTime());
        } catch (Exception e) {
            if (isOrderNotExist(e)) {
                return null;
            }
            throw wrap("查询退款单", outRefundNo, e);
        }
    }

    /* ==================== 商家转账到零钱（新版 transfer-bills） ==================== */

    @Override
    public TransferResult transfer(TransferCommand command) {
        validateOutBillNo(command.outBillNo());
        if (command.amountFen() <= 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "转账金额必须大于 0");
        }
        if (!StringUtils.hasText(command.openid())) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "收款人 openid 不能为空");
        }
        if (command.amountFen() >= NAME_REQUIRED_AMOUNT_FEN && !StringUtils.hasText(command.userName())) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "转账金额≥2000元需填写收款人真实姓名");
        }

        if (properties.isMockEnabled()) {
            log.info("[WX-PAY][mock] 转账受理成功 outBillNo={} amountFen={} to={}",
                    command.outBillNo(), command.amountFen(), command.openid());
            // mock 模拟"需用户确认"路径，前端按 WAIT_USER_CONFIRM 处理即可
            return new TransferResult("mock-bill-" + command.outBillNo(), "WAIT_USER_CONFIRM",
                    "mock-package-" + command.outBillNo(), null);
        }
        assertReal();

        TransferBillRequest req = new TransferBillRequest();
        req.setAppid(properties.getAppid());
        req.setOutBillNo(command.outBillNo());
        req.setTransferSceneId(properties.getTransferSceneId());
        req.setOpenid(command.openid());
        req.setTransferAmount(command.amountFen());
        req.setTransferRemark(truncate(command.remark(), 32));
        req.setNotifyUrl(payConfig.transferNotifyUrl());
        req.setUserRecvPerception(truncate(properties.getTransferUserRecvPerception(), 32));
        req.setTransferSceneReportInfos(java.util.List.of(
                TransferBillRequest.SceneReportInfo.of("岗位类型", properties.getTransferPostType()),
                TransferBillRequest.SceneReportInfo.of("报酬说明", properties.getTransferRemarkDesc())));

        // 单笔≥2000元需加密上报姓名（RSA-OAEP + 微信平台证书）
        HttpHeaders headers = new HttpHeaders();
        if (command.amountFen() >= NAME_REQUIRED_AMOUNT_FEN && StringUtils.hasText(command.userName())) {
            var encryptor = payConfig.getConfig().createEncryptor();
            req.setUserName(encryptor.encrypt(command.userName()));
            headers.addHeader("Wechatpay-Serial", encryptor.getWechatpaySerial());
        }

        try {
            HttpResponse<TransferBillResponse> resp = post(TRANSFER_BASE, headers, req, TransferBillResponse.class);
            TransferBillResponse body = resp.getServiceResponse();
            log.info("[WX-PAY] 转账受理 outBillNo={} billNo={} state={}",
                    command.outBillNo(), body.getTransferBillNo(), body.getState());
            return new TransferResult(body.getTransferBillNo(), body.getState(),
                    body.getPackageInfo(), body.getCreateTime());
        } catch (Exception e) {
            throw wrap("发起转账", command.outBillNo(), e);
        }
    }

    @Override
    public TransferQueryResult queryTransfer(String outBillNo) {
        if (properties.isMockEnabled()) {
            return null;
        }
        assertReal();
        try {
            HttpResponse<TransferBillDetail> resp = get(TRANSFER_QUERY_BY_OUT + outBillNo, TransferBillDetail.class);
            TransferBillDetail d = resp.getServiceResponse();
            return new TransferQueryResult(d.getTransferBillNo(), d.getState(), d.getFailReason(),
                    d.getTransferAmount(), d.getPackageInfo());
        } catch (Exception e) {
            if (isOrderNotExist(e)) {
                return null;
            }
            throw wrap("查询转账单", outBillNo, e);
        }
    }

    @Override
    public String cancelTransfer(String outBillNo) {
        if (properties.isMockEnabled()) {
            return "CANCELLED";
        }
        assertReal();
        try {
            var body = java.util.Map.of("out_bill_no", outBillNo);
            HttpResponse<TransferBillDetail> resp = post(
                    String.format(TRANSFER_CANCEL, outBillNo), new HttpHeaders(), body, TransferBillDetail.class);
            return resp.getServiceResponse().getState();
        } catch (Exception e) {
            throw wrap("撤销转账", outBillNo, e);
        }
    }

    /* ==================== 底层 HTTP 帮助（复用 SDK 的带签名/验签 HttpClient） ==================== */

    private <T> HttpResponse<T> post(String url, HttpHeaders headers, Object body, Class<T> clazz) {
        HttpHeaders h = headers == null ? new HttpHeaders() : headers;
        h.addHeader("Accept", MediaType.APPLICATION_JSON.getValue());
        h.addHeader("Content-Type", MediaType.APPLICATION_JSON.getValue());
        HttpRequest request = new HttpRequest.Builder()
                .httpMethod(HttpMethod.POST)
                .url(url)
                .headers(h)
                .body(new JsonRequestBody.Builder().body(gson.toJson(body)).build())
                .build();
        return payConfig.getHttpClient().execute(request, clazz);
    }

    private <T> HttpResponse<T> get(String url, Class<T> clazz) {
        HttpHeaders h = new HttpHeaders();
        h.addHeader("Accept", MediaType.APPLICATION_JSON.getValue());
        HttpRequest request = new HttpRequest.Builder()
                .httpMethod(HttpMethod.GET)
                .url(url)
                .headers(h)
                .build();
        return payConfig.getHttpClient().execute(request, clazz);
    }

    /* ==================== 公共校验与异常封装 ==================== */

    private void validateOutTradeNo(String v) {
        if (!StringUtils.hasText(v) || v.length() > 32) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "商户订单号非法（1-32 位）");
        }
    }

    private void validateOutBillNo(String v) {
        if (!StringUtils.hasText(v) || v.length() > 32) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "商户转账单号非法（1-32 位）");
        }
    }

    /** 真实模式前置断言：未就绪时 fail-closed，绝不允许用半截配置调微信。 */
    private void assertReal() {
        if (properties.isMockEnabled()) {
            throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "微信支付未配置（mock 模式）");
        }
        if (!payConfig.isReady()) {
            throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "微信支付 SDK 未就绪，请联系管理员");
        }
    }

    /** 微信"订单不存在"错误码（不同接口文案略有差异，统一按缺失处理）。 */
    private boolean isOrderNotExist(Exception e) {
        String code = extractErrorCode(e);
        return "ORDER_NOT_EXISTS".equals(code) || "RESOURCE_NOT_EXISTS".equals(code)
                || "NOT_FOUND".equals(code) || "INVALID_REQUEST".equals(code);
    }

    private String extractErrorCode(Exception e) {
        if (e instanceof ServiceException se) {
            return se.getErrorCode();
        }
        Throwable cause = e.getCause();
        if (cause instanceof ServiceException se) {
            return se.getErrorCode();
        }
        return "";
    }

    /** 把微信各种异常转成统一 BizException，并附上可排查的微信错误码/文案（绝不包含私钥）。 */
    private BizException wrap(String action, String bizNo, Exception e) {
        String wxCode = extractErrorCode(e);
        String msg;
        if (e instanceof ValidationException) {
            msg = action + "参数校验失败：" + e.getMessage();
        } else if (e instanceof HttpException he) {
            msg = action + "网络异常：" + he.getMessage();
        } else if (e instanceof ServiceException se) {
            msg = action + "被微信拒绝[" + (wxCode == null ? "" : wxCode) + "]：" + se.getErrorMessage();
        } else if (e instanceof MalformedMessageException) {
            msg = action + "微信应答解析失败（可能证书/密钥不匹配）";
        } else {
            msg = action + "失败：" + e.getMessage();
        }
        log.error("[WX-PAY] {} 失败 bizNo={} wxCode={}", action, bizNo, wxCode, e);
        return new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, msg);
    }

    private static String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() > max ? s.substring(0, max) : s;
    }

    /** 微信时间格式：yyyy-MM-dd'T'HH:mm:ss+08:00（东八区，固定偏移）。 */
    private static String formatWxTime(long epochMillis) {
        java.time.LocalDateTime ldt = java.time.Instant.ofEpochMilli(epochMillis)
                .atZone(java.time.ZoneId.of("Asia/Shanghai")).toLocalDateTime();
        return ldt.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXXX"));
    }
}
