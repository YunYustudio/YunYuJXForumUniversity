package yunyu.jxforum.core.support.client;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 生产环境启动期微信支付就绪校验（core-service 专属）。
 *
 * <p>仅在 {@code prod} profile 下激活。真实支付开启时，若 SDK 未就绪
 * （商户号/序列号/私钥/APIv3 密钥配错或启动期网络不通），直接拒绝启动，
 * 避免服务"裸奔"接受未验签回调而被伪造免单（与 SecurityStartupValidator 同源 fail-fast）。</p>
 */
@Slf4j
@Component
@Profile("prod")
@RequiredArgsConstructor
public class PaymentReadinessValidator implements ApplicationRunner {

    private final WxPayProperties wxPayProperties;
    private final WechatPayConfig wechatPayConfig;

    @Override
    public void run(ApplicationArguments args) {
        if (wxPayProperties.isMockEnabled()) {
            return; // 联调 mock 模式不校验
        }
        if (!wechatPayConfig.isReady()) {
            throw new IllegalStateException(
                    "🛑 生产环境微信支付 SDK 未就绪（凭证配错或网络不通），拒绝启动。" +
                    "请检查数据库支付配置、CONFIG_AES_KEY 与出网策略后重启。");
        }
        log.info("[WX-PAY] 启动期微信支付就绪校验通过");
    }
}
