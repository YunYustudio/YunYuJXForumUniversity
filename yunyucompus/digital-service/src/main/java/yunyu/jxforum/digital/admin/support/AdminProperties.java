package yunyu.jxforum.digital.admin.support;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 管理后台可调项。
 */
@Component
@ConfigurationProperties(prefix = "yunyu.admin")
public class AdminProperties {

    /** 后台登录态有效期(ms)，默认 2 小时（远短于小程序端 7 天）。 */
    private long tokenTtl = 2L * 60 * 60 * 1000;

    /** 登录失败次数上限，超过后锁定。 */
    private int loginFailLimit = 5;

    /** 锁定时长(秒)，默认 15 分钟。 */
    private long loginLockSeconds = 15L * 60;

    public long getTokenTtl() {
        return tokenTtl;
    }

    public void setTokenTtl(long tokenTtl) {
        this.tokenTtl = tokenTtl;
    }

    public int getLoginFailLimit() {
        return loginFailLimit;
    }

    public void setLoginFailLimit(int loginFailLimit) {
        this.loginFailLimit = loginFailLimit;
    }

    public long getLoginLockSeconds() {
        return loginLockSeconds;
    }

    public void setLoginLockSeconds(long loginLockSeconds) {
        this.loginLockSeconds = loginLockSeconds;
    }
}
