package yunyu.jxforum.digital.push.client;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 推送域可调项。
 * <p>dev 环境默认 {@code mock=true}：只写流水与日志、不真发消息，避免本地联调误触发用户推送。
 */
@Component
@ConfigurationProperties(prefix = "yunyu.push")
public class PushProperties {

    /** 是否 mock（不真调微信 / 桌面推送助手）。 */
    private boolean mock = true;

    /** 小程序 AppID（下发订阅消息需要）。 */
    private String appId = "";

    /** 小程序 AppSecret。 */
    private String appSecret = "";

    /** 桌面企微推送助手的 HTTP 地址。 */
    private String pusherBaseUrl = "http://127.0.0.1:5000";

    /** 推送渠道标识。 */
    private String channel = "wecom_pusher";

    /** 桌面推送助手共享令牌（X-Pusher-Token）。为空表示不校验（dev 联调用）。 */
    private String pusherToken = "";

    /** 单轮推送最多处理的帖子数，防止一次刷屏。 */
    private int scanBatchSize = 20;

    /** 是否开启企微推送轮询定时任务。 */
    private boolean wecomScanEnabled = true;

    /** HTTP 超时（毫秒）。 */
    private int timeoutMillis = 5000;

    public boolean isMock() {
        return mock;
    }

    public void setMock(boolean mock) {
        this.mock = mock;
    }

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getAppSecret() {
        return appSecret;
    }

    public void setAppSecret(String appSecret) {
        this.appSecret = appSecret;
    }

    public String getPusherBaseUrl() {
        return pusherBaseUrl;
    }

    public void setPusherBaseUrl(String pusherBaseUrl) {
        this.pusherBaseUrl = pusherBaseUrl;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public String getPusherToken() {
        return pusherToken;
    }

    public void setPusherToken(String pusherToken) {
        this.pusherToken = pusherToken;
    }

    public int getScanBatchSize() {
        return scanBatchSize;
    }

    public void setScanBatchSize(int scanBatchSize) {
        this.scanBatchSize = scanBatchSize;
    }

    public boolean isWecomScanEnabled() {
        return wecomScanEnabled;
    }

    public void setWecomScanEnabled(boolean wecomScanEnabled) {
        this.wecomScanEnabled = wecomScanEnabled;
    }

    public int getTimeoutMillis() {
        return timeoutMillis;
    }

    public void setTimeoutMillis(int timeoutMillis) {
        this.timeoutMillis = timeoutMillis;
    }
}
