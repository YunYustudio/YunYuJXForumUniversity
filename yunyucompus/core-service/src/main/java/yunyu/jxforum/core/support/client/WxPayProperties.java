package yunyu.jxforum.core.support.client;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import lombok.Data;

/**
 * 微信支付 V3 配置。
 * <p>支付凭据由 {@code sysAll_config} 的 AES 密文加载到内存，不从 yml 读取。
 *
 * <p>私钥支持两种注入方式（任选其一，优先 {@code privateKey} 内容）：
 * <ul>
 *   <li>{@code privateKey}：直接注入 PEM 文本（推荐容器/K8s Secret 注入，避免挂载文件）</li>
 *   <li>{@code privateKeyPath}：注入 PEM 文件路径（兼容本地挂载）</li>
 * </ul>
 *
 * <p>回调地址只需配置公网基址 {@code notifyBaseUrl}（如 https://pay.example.com），
 * 各业务回调路径由代码统一拼接，避免每处硬编码。
 */
@Data
@Component
@ConfigurationProperties(prefix = "yunyu.wx-pay")
public class WxPayProperties {

    /**
     * 是否使用 mock 支付（不调微信，直接模拟支付/转账/退款成功）。
     * <p>dev 默认 true，方便无商户号时跑通全链路；prod 必须 false（由 ProdSecurityValidator 强校验）。
     */
    private boolean mockEnabled = true;

    /** 小程序 appid（JSAPI 支付必填）。 */
    private String appid = "";

    /** 微信支付商户号（mchid）。 */
    private String mchId = "";

    /** 商户 API 证书序列号（serial_no）。 */
    private String mchSerialNo = "";

    /** APIv3 密钥（32 字节，用于回调报文 AES-256-GCM 解密 + 平台证书解密）。 */
    private String apiV3Key = "";

    /** 商户 API 私钥 PEM 内容（优先于 privateKeyPath）。 */
    private String privateKey = "";

    /** 商户 API 私钥文件路径（apiclient_key.pem）。 */
    private String privateKeyPath = "";

    /** 支付/退款/转账回调公网基址，例如 https://pay.example.com（结尾不要带 /）。 */
    private String notifyBaseUrl = "";

    /** 退款异步通知完整 HTTPS 地址；为空时回退为 notifyBaseUrl + 默认退款路径。 */
    private String refundNotifyUrl = "";

    /**
     * 商家转账到零钱「转账场景 ID」。
     * <p>1005 = 佣金报酬（校园跑腿赏金最匹配）。需在商户平台申请开通对应场景后才可用。
     */
    private String transferSceneId = "1005";

    /**
     * 转账场景报备信息「岗位类型」（场景 1005 必填，需与商户平台报备一致）。
     */
    private String transferPostType = "校园跑腿";

    /**
     * 转账场景报备信息「报酬说明」（场景 1005 必填）。
     */
    private String transferRemarkDesc = "跑腿赏金";

    /** 转账用户收款感知描述（展示在微信收款通知，≤32 字）。 */
    private String transferUserRecvPerception = "劳务报酬";

    /* ---------- HTTP 超时（毫秒）：资金接口不允许长时间挂起，避免线程池被拖垮 ---------- */

    private int connectTimeoutMs = 3000;
    private int readTimeoutMs = 10000;
    private int writeTimeoutMs = 10000;

    /**
     * 支付单有效期（分钟）。超时未支付则微信侧自动关单，本地对账任务同步置为已关闭。
     */
    private int payExpireMinutes = 15;

    /**
     * mock 模式下支付是否自动成功（默认 true）。
     * <p>true：本地无需商户号即可跑通「下单 → 支付成功 → 业务推进」完整闭环；
     * false：下单返回未支付参数，需前端走 {@code wx.requestPayment} 后由本地 mock 回调/查单驱动，
     * 用于联调前端支付结果轮询逻辑。
     */
    private boolean mockPayAutoSuccess = true;

    /**
     * mock 模式下退款是否自动成功（默认 true）。false 时退款停留在 processing，由前端/对账驱动。
     */
    private boolean mockRefundAutoSuccess = true;

    /**
     * mock 模式下转账是否自动成功（默认 true）。
     * <p><b>注意</b>：无论此处如何设置，转账受理结果固定返回 {@code WAIT_USER_CONFIRM}（携 package_info），
     * 以真实模拟新版商家转账"收款人需在小程序内确认收款"的路径——这是生产事故高发点，必测。
     * true 时再由支付中心异步补一笔成功落地，使 dev 闭环可完整跑通。
     */
    private boolean mockTransferAutoSuccess = true;

    /**
     * 是否真实可用：mock=false 且 5 项核心配置齐全，才允许发起真实微信请求。
     */
    public boolean isRealConfigured() {
        return !mockEnabled
                && StringUtils.hasText(mchId)
                && StringUtils.hasText(mchSerialNo)
                && StringUtils.hasText(apiV3Key)
                && StringUtils.hasText(appid)
                && (StringUtils.hasText(privateKey) || StringUtils.hasText(privateKeyPath));
    }

    /**
     * 解析商户 API 私钥 PEM 文本（优先内容注入，否则读文件）。
     *
     * <p>做了两项容错，避免运维踩坑：
     * <ol>
     *   <li>环境变量注入 PEM 时换行常被写成字面量 {@code \n}，这里统一还原为真实换行</li>
     *   <li>去掉 Windows 换行 {@code \r}，避免 Base64 解码失败</li>
     * </ol>
     *
     * <p><b>安全约束</b>：私钥内容任何时候都不得写日志、不得进入异常 message。
     *
     * @throws IllegalStateException 私钥未配置或文件读取失败
     */
    public String resolvePrivateKeyPem() {
        String pem = privateKey;
        if (!StringUtils.hasText(pem) && StringUtils.hasText(privateKeyPath)) {
            try {
                pem = new String(Files.readAllBytes(Paths.get(privateKeyPath)), StandardCharsets.UTF_8);
            } catch (Exception e) {
                // 只暴露路径，不暴露内容
                throw new IllegalStateException("读取微信支付私钥文件失败: " + privateKeyPath, e);
            }
        }
        if (!StringUtils.hasText(pem)) {
            throw new IllegalStateException("微信支付私钥未配置（yunyu.wx-pay.private-key 或 private-key-path 至少填一个）");
        }
        return pem.replace("\\n", "\n").replace("\r", "").trim();
    }
}
