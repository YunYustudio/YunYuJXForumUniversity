package yunyu.jxforum.core.support.client;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 跨服务调用 digital-service 的内部凭证与基地址。
 * <p>对应 yml：{@code yunyu.internal.token} / {@code yunyu.internal.digital-base-url}，
 * 两侧 {@code INTERNAL_TOKEN} 必须一致，否则 digital 返回 {@code AUTH_INTERNAL_TOKEN_INVALID}。
 */
@Component
@ConfigurationProperties(prefix = "yunyu.internal")
public class InternalProperties {

    private String token = "dev-internal-token";

    private String digitalBaseUrl = "http://127.0.0.1:4502";

    /** 内部调用超时（毫秒）。 */
    private int timeoutMillis = 3000;

    /**
     * 是否以 mock 方式处理跨服务写调用（积分扣减等）。
     * <p>dev 单跑 core 时置 true，避免因 digital 未启动而阻塞联调；生产必须 false。
     */
    private boolean mock = true;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getDigitalBaseUrl() {
        return digitalBaseUrl;
    }

    public void setDigitalBaseUrl(String digitalBaseUrl) {
        this.digitalBaseUrl = digitalBaseUrl;
    }

    public int getTimeoutMillis() {
        return timeoutMillis;
    }

    public void setTimeoutMillis(int timeoutMillis) {
        this.timeoutMillis = timeoutMillis;
    }

    public boolean isMock() {
        return mock;
    }

    public void setMock(boolean mock) {
        this.mock = mock;
    }
}
