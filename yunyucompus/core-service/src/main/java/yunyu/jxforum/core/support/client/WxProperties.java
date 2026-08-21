package yunyu.jxforum.core.support.client;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 微信小程序开放能力配置。
 * <p>appid/secret <b>只从环境变量注入、绝不落库、绝不写死</b>（《用户模块开发文档》第八章）。
 */
@Component
@ConfigurationProperties(prefix = "yunyu.wx")
public class WxProperties {

    private String appid = "";

    private String secret = "";

    private String code2sessionUrl = "https://api.weixin.qq.com/sns/jscode2session";

    /**
     * 是否使用 mock 登录（不调微信，按 code 派生稳定 openid）。
     * <p>dev 默认 true，方便前端/后端在没有小程序资质时联调；prod 必须 false。
     */
    private boolean mockLogin = true;

    /**
     * 是否启用微信内容安全检测（msgSecCheck v2）。
     * <p>需要正式 appid/secret，dev 默认关闭；关闭时发帖只走本地过滤引擎。
     */
    private boolean contentSecurityEnabled = false;

    /** 检测服务不可用时是否拒绝 UGC；生产默认通过配置开启。 */
    private boolean contentSecurityStrict = true;

    private String accessTokenUrl = "https://api.weixin.qq.com/cgi-bin/token";

    private String msgSecCheckUrl = "https://api.weixin.qq.com/wxa/msg_sec_check";

    private String imgSecCheckUrl = "https://api.weixin.qq.com/wxa/img_sec_check";

    public String getAppid() {
        return appid;
    }

    public void setAppid(String appid) {
        this.appid = appid;
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public String getCode2sessionUrl() {
        return code2sessionUrl;
    }

    public void setCode2sessionUrl(String code2sessionUrl) {
        this.code2sessionUrl = code2sessionUrl;
    }

    public boolean isMockLogin() {
        return mockLogin;
    }

    public void setMockLogin(boolean mockLogin) {
        this.mockLogin = mockLogin;
    }

    public boolean isContentSecurityEnabled() {
        return contentSecurityEnabled;
    }

    public void setContentSecurityEnabled(boolean contentSecurityEnabled) {
        this.contentSecurityEnabled = contentSecurityEnabled;
    }

    public boolean isContentSecurityStrict() {
        return contentSecurityStrict;
    }

    public void setContentSecurityStrict(boolean contentSecurityStrict) {
        this.contentSecurityStrict = contentSecurityStrict;
    }

    public String getAccessTokenUrl() {
        return accessTokenUrl;
    }

    public void setAccessTokenUrl(String accessTokenUrl) {
        this.accessTokenUrl = accessTokenUrl;
    }

    public String getMsgSecCheckUrl() {
        return msgSecCheckUrl;
    }

    public void setMsgSecCheckUrl(String msgSecCheckUrl) {
        this.msgSecCheckUrl = msgSecCheckUrl;
    }

    public String getImgSecCheckUrl() {
        return imgSecCheckUrl;
    }

    public void setImgSecCheckUrl(String imgSecCheckUrl) {
        this.imgSecCheckUrl = imgSecCheckUrl;
    }
}
