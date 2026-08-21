package yunyu.jxforum.common.security;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * 生产环境启动期安全 fail-fast 校验。
 *
 * <p>仅在 {@code prod} profile 下激活（dev/test 允许使用默认占位密钥联调）。
 * 任一校验不通过即抛出 {@link IllegalStateException} 阻断启动，迫使运维在
 * {@code /opt/yunyu-forum/.env} 中修正密钥 / 关闭 mock 后才能上线，杜绝
 * “带着默认密钥或开启 mock 直接裸奔生产”的事故。</p>
 *
 * <p>校验项：
 * <ol>
 *   <li>JWT 签名密钥非默认占位值（三服务共用，必查）；</li>
 *   <li>内部调用令牌非默认 / 非空（core、digital）；</li>
 *   <li>实名核验 HMAC key 非默认（core）；</li>
 *   <li>全部 mock 开关在 prod 下必须为 false（wx 登录 / 微信支付 / 实名 / 内部 / 推送）；</li>
 *   <li>后台鉴权 internal-token-bypass 必须为 false。</li>
 * </ol>
 */
@Component
@Profile("prod")
public class SecurityStartupValidator implements ApplicationRunner {

    private static final String DEFAULT_JWT_SECRET = "jx-yunyu-forum-default-dev-secret-please-change-me";
    private static final String DEFAULT_INTERNAL_TOKEN = "dev-internal-token";
    private static final String DEFAULT_IDENTITY_HMAC_KEY = "jx-yunyu-identity-hmac-default-key";

    private final Environment env;

    public SecurityStartupValidator(Environment env) {
        this.env = env;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> violations = new ArrayList<>();

        // 1) JWT 密钥：三服务都有，必查
        String jwtSecret = env.getProperty("yunyu.jwt.secret");
        if (DEFAULT_JWT_SECRET.equals(jwtSecret)) {
            violations.add("yunyu.jwt.secret 仍为默认占位值，请通过环境变量 JWT_SECRET 注入 >=32 字符的随机密钥");
        }

        // 2) 内部调用令牌：仅 core / digital 有此配置
        String internalToken = env.getProperty("yunyu.internal.token");
        if (internalToken != null && (DEFAULT_INTERNAL_TOKEN.equals(internalToken) || internalToken.isBlank())) {
            violations.add("yunyu.internal.token 仍为默认占位值或为空，请通过环境变量 INTERNAL_TOKEN 注入随机令牌");
        }

        // 3) 实名核验 HMAC key：仅 core 有此配置
        String hmacKey = env.getProperty("yunyu.identity.hmac-key");
        if (DEFAULT_IDENTITY_HMAC_KEY.equals(hmacKey)) {
            violations.add("yunyu.identity.hmac-key 仍为默认占位值，请通过环境变量 IDENTITY_HMAC_KEY 注入随机密钥");
        }

        // 4) mock 开关：prod 下必须全部关闭（属性不存在的服务自动跳过）
        checkMockOff(violations, "yunyu.wx.mock-login", "微信登录");
        checkMockOff(violations, "yunyu.wx-pay.mock-enabled", "微信支付");
        checkMockOff(violations, "yunyu.identity.mock-enabled", "实名核验");
        checkMockOff(violations, "yunyu.internal.mock", "内部调用");
        checkMockOff(violations, "yunyu.push.mock", "消息推送");

        // 5) 后台鉴权旁路必须关闭
        Boolean bypass = env.getProperty("yunyu.auth.internal-token-bypass", Boolean.class);
        if (Boolean.TRUE.equals(bypass)) {
            violations.add("yunyu.auth.internal-token-bypass 在 prod 下必须为 false，请勿覆盖为 true");
        }

        if (!violations.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            sb.append("🛑 生产环境安全校验未通过，拒绝启动（详见 docs/上线前安全审查清单）：\n");
            for (int i = 0; i < violations.size(); i++) {
                sb.append("  ").append(i + 1).append(". ").append(violations.get(i)).append('\n');
            }
            sb.append("请在 /opt/yunyu-forum/.env 中修正上述项后重启服务。");
            throw new IllegalStateException(sb.toString());
        }
    }

    private void checkMockOff(List<String> violations, String key, String label) {
        Boolean v = env.getProperty(key, Boolean.class);
        if (Boolean.TRUE.equals(v)) {
            violations.add(key + "（" + label + "）在 prod 下必须为 false，请关闭该 mock 开关");
        }
    }
}
