package yunyu.jxforum.core.support.client;

import com.wechat.pay.java.core.Config;
import com.wechat.pay.java.core.RSAAutoCertificateConfig;
import com.wechat.pay.java.core.http.DefaultHttpClientBuilder;
import com.wechat.pay.java.core.http.HttpClient;
import com.wechat.pay.java.core.notification.NotificationParser;
import com.wechat.pay.java.service.payments.jsapi.JsapiServiceExtension;
import com.wechat.pay.java.service.refund.RefundService;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.scheduling.annotation.Scheduled;
import yunyu.jxforum.common.security.ConfigAesCipher;
import yunyu.jxforum.core.support.config.SysConfigReader;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 微信支付 V3 官方 SDK 工厂（{@code wechatpay-java}）。
 *
 * <p><b>为什么用官方 SDK 而不是手写 RestTemplate：</b>
 * <ul>
 *   <li>{@link RSAAutoCertificateConfig} 会在启动时下载平台证书、并<b>定时自动刷新</b>，
 *       彻底避免"证书过期导致回调验签全挂"这类线上事故</li>
 *   <li>{@link HttpClient} 自动完成请求签名（Authorization）+ <b>应答签名校验</b>，
 *       防止响应被中间人篡改；错误应答自动抛 {@code ServiceException} 并带 errorCode</li>
 *   <li>{@link NotificationParser} 统一完成回调「验签 + AES-256-GCM 解密 + 反序列化」</li>
 * </ul>
 *
 * <p><b>初始化策略（fail-safe 而非 fail-open）：</b>
 * 只有真实配置完全齐全（{@code mock-enabled=false} 且五项必填齐备）才构建 SDK；
 * 否则所有句柄保持 {@code null}，由调用方走 mock 或直接 fail-closed 报错，
 * <b>绝不允许用半截配置去碰真实资金链路</b>。
 *
 * <p><b>线程安全：</b>SDK 的 Config / Service / HttpClient 均为线程安全对象，
 * 全局单例复用即可（内部持有连接池，切勿每次请求 new）。
 *
 * @author 蕴宇数字智创工作室
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WechatPayConfig {

    /** 支付回调路径（网关 /wechatapi/** → core /api/**）。 */
    public static final String PAY_NOTIFY_PATH = "/wechatapi/payment/notify/pay";
    /** 退款回调路径。 */
    public static final String REFUND_NOTIFY_PATH = "/wechatapi/payment/notify/refund";
    /** 商家转账回调路径。 */
    public static final String TRANSFER_NOTIFY_PATH = "/wechatapi/payment/notify/transfer";

    private final WxPayProperties properties;
    private final SysConfigReader sysConfigReader;
    private final ConfigAesCipher configAesCipher;

    /** 官方 SDK 根配置（同时实现 NotificationConfig，可直接用于回调验签）。 */
    @Getter
    private volatile RSAAutoCertificateConfig config;

    /** JSAPI 下单/查单服务（Extension 版可一次性返回前端调起支付所需的 paySign）。 */
    @Getter
    private volatile JsapiServiceExtension jsapiService;

    /** 退款服务。 */
    @Getter
    private volatile RefundService refundService;

    /** 通用 HTTP 客户端：用于 SDK 尚未覆盖的接口（新版商家转账 transfer-bills）。 */
    @Getter
    private volatile HttpClient httpClient;

    /** 回调解析器：验签 + 解密 + 反序列化一步到位。 */
    @Getter
    private volatile NotificationParser notificationParser;
    private volatile String credentialFingerprint = "";

    @PostConstruct
    public void init() {
        loadDatabaseCredentials();
        if (!properties.isRealConfigured()) {
            log.warn("[WX-PAY] 真实微信支付未启用（mock={}），跳过 SDK 初始化", properties.isMockEnabled());
            return;
        }
        try {
            // 注意：Builder 内部会立即拉取平台证书，网络/配置有误会在此抛异常——启动即暴露问题，好过线上才发现
            RSAAutoCertificateConfig cfg = new RSAAutoCertificateConfig.Builder()
                    .merchantId(properties.getMchId())
                    .privateKey(properties.resolvePrivateKeyPem())
                    .merchantSerialNumber(properties.getMchSerialNo())
                    .apiV3Key(properties.getApiV3Key())
                    .build();

            HttpClient client = new DefaultHttpClientBuilder()
                    .config(cfg)
                    .connectTimeoutMs(properties.getConnectTimeoutMs())
                    .readTimeoutMs(properties.getReadTimeoutMs())
                    .writeTimeoutMs(properties.getWriteTimeoutMs())
                    .build();

            this.config = cfg;
            this.httpClient = client;
            // 复用同一个 HttpClient，避免每个 Service 各自持有一套连接池
            this.jsapiService = new JsapiServiceExtension.Builder()
                    .config(cfg).httpClient(client).signType("RSA").build();
            this.refundService = new RefundService.Builder()
                    .config(cfg).httpClient(client).build();
            this.notificationParser = new NotificationParser(cfg);

            log.info("[WX-PAY] 微信支付 SDK 初始化成功 mchId={} appid={} payNotify={}",
                    properties.getMchId(), properties.getAppid(), payNotifyUrl());
        } catch (Exception e) {
            // 不抛出：避免因微信侧短暂不可用导致整个服务起不来；由 isReady() 兜底 fail-closed
            log.error("[WX-PAY] 微信支付 SDK 初始化失败，真实支付将不可用（请检查商户号/序列号/私钥/APIv3密钥与出网策略）", e);
            reset();
        }
    }

    private void loadDatabaseCredentials() {
        String appId = sysConfigReader.getString("appId", "");
        String mchId = sysConfigReader.getString("payMchId", "");
        String certId = sysConfigReader.getString("payCertId", "");
        String notifyUrl = sysConfigReader.getString("payNotifyUrl", "");
        String refundNotifyUrl = sysConfigReader.getString("payRefundNotifyUrl", "");
        String privateKey = sysConfigReader.getString("payPrivateKeyEncrypted", "");
        String apiV3Key = sysConfigReader.getString("payApiV3KeyEncrypted", "");
        properties.setAppid(appId);
        properties.setMchId(mchId);
        properties.setMchSerialNo(certId);
        properties.setNotifyBaseUrl(notifyUrl);
        properties.setRefundNotifyUrl(refundNotifyUrl);
        properties.setPrivateKey(StringUtils.hasText(privateKey) ? configAesCipher.decrypt(privateKey) : "");
        properties.setApiV3Key(StringUtils.hasText(apiV3Key) ? configAesCipher.decrypt(apiV3Key) : "");
        properties.setPrivateKeyPath("");
        credentialFingerprint = String.join("\u0000", appId, mchId, certId, notifyUrl,
                refundNotifyUrl, privateKey, apiV3Key);
    }

    /** Detect admin-side credential changes and rebuild the SDK without a service restart. */
    @Scheduled(fixedDelayString = "${yunyu.wx-pay.config-refresh-millis:30000}")
    public synchronized void refreshDatabaseCredentials() {
        String current = String.join("\u0000",
                sysConfigReader.getString("appId", ""),
                sysConfigReader.getString("payMchId", ""),
                sysConfigReader.getString("payCertId", ""),
                sysConfigReader.getString("payNotifyUrl", ""),
                sysConfigReader.getString("payRefundNotifyUrl", ""),
                sysConfigReader.getString("payPrivateKeyEncrypted", ""),
                sysConfigReader.getString("payApiV3KeyEncrypted", ""));
        if (!current.equals(credentialFingerprint)) {
            log.info("[WX-PAY] 检测到数据库支付配置变化，重新初始化 SDK");
            reinitialize();
        }
    }

    private void reset() {
        this.config = null;
        this.jsapiService = null;
        this.refundService = null;
        this.httpClient = null;
        this.notificationParser = null;
    }

    /**
     * 尝试重新初始化（供运维在修正配置或网络恢复后手动触发，避免必须重启进程）。
     *
     * @return 重建后是否就绪
     */
    public synchronized boolean reinitialize() {
        reset();
        init();
        return isReady();
    }

    /** SDK 是否可用于真实资金链路。 */
    public boolean isReady() {
        return config != null && jsapiService != null && refundService != null
                && httpClient != null && notificationParser != null;
    }

    public String payNotifyUrl() {
        return normalizeBase() + PAY_NOTIFY_PATH;
    }

    public String refundNotifyUrl() {
        String configured = properties.getRefundNotifyUrl();
        if (StringUtils.hasText(configured)) {
            if (!configured.startsWith("https://")) {
                throw new IllegalStateException("微信退款回调地址必须为 https：" + configured);
            }
            return configured;
        }
        return normalizeBase() + REFUND_NOTIFY_PATH;
    }

    public String transferNotifyUrl() {
        return normalizeBase() + TRANSFER_NOTIFY_PATH;
    }

    private String normalizeBase() {
        String base = properties.getNotifyBaseUrl();
        if (!StringUtils.hasText(base)) {
            throw new IllegalStateException("微信支付回调基址未配置（yunyu.wx-pay.notify-base-url）");
        }
        if (!base.startsWith("https://")) {
            // 微信要求回调地址必须 https，且不能带参数——提前拦住配置错误
            throw new IllegalStateException("微信支付回调基址必须为 https：" + base);
        }
        return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    /** 暴露给调用方，避免到处注入 properties。 */
    public WxPayProperties props() {
        return properties;
    }

    /** SDK 未直接暴露 Config 类型时的兼容出口。 */
    public Config rawConfig() {
        return config;
    }
}
