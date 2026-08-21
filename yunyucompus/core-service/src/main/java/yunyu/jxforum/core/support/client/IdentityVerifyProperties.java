package yunyu.jxforum.core.support.client;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 实名核验配置。
 * <p>secret_key / secret_id <b>只从环境变量注入、绝不落库</b>。
 */
@Component
@ConfigurationProperties(prefix = "yunyu.identity")
public class IdentityVerifyProperties {

    /**
     * 是否使用 mock 核验（不调第三方，直接返回核验通过）。
     * <p>dev 默认 true，方便无腾讯云资质时联调；prod 必须 false。
     */
    private boolean mockEnabled = true;

    /** 核验服务商：tencent_cloud / alibaba_cloud / mock。 */
    private String provider = "mock";

    /** 腾讯云 secretId。 */
    private String secretId = "";

    /** 腾讯云 secretKey。 */
    private String secretKey = "";

    /** 腾讯云核验 API 端点。 */
    private String apiUrl = "https://faceid.tencentcloudapi.com";

    /** HMAC 密钥（用于身份证号不可逆摘要，防一证多号）。 */
    private String hmacKey = "jx-yunyu-identity-hmac-default-key";

    /** 腾讯云地域（faceid 默认 ap-guangzhou）。 */
    private String region = "ap-guangzhou";

    public boolean isMockEnabled() {
        return mockEnabled;
    }

    public void setMockEnabled(boolean mockEnabled) {
        this.mockEnabled = mockEnabled;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getSecretId() {
        return secretId;
    }

    public void setSecretId(String secretId) {
        this.secretId = secretId;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }

    public String getHmacKey() {
        return hmacKey;
    }

    public void setHmacKey(String hmacKey) {
        this.hmacKey = hmacKey;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }
}
