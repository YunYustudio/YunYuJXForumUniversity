package yunyu.jxforum.digital.support.client;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 跨服务内部凭证（digital-service 侧）。
 * <p>对应 yml：{@code yunyu.internal.token}，须与 core-service 的 {@code INTERNAL_TOKEN} 一致。
 */
@Component
@ConfigurationProperties(prefix = "yunyu.internal")
public class InternalProperties {

    private String token = "dev-internal-token";

    private String coreBaseUrl = "http://127.0.0.1:4501";

    /** digital 调用 core 内部接口超时（毫秒）。 */
    private int timeoutMillis = 3000;

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getCoreBaseUrl() {
        return coreBaseUrl;
    }

    public void setCoreBaseUrl(String coreBaseUrl) {
        this.coreBaseUrl = coreBaseUrl;
    }

    public int getTimeoutMillis() {
        return timeoutMillis;
    }

    public void setTimeoutMillis(int timeoutMillis) {
        this.timeoutMillis = timeoutMillis;
    }
}
