package yunyu.jxforum.core.payment.support;

import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Component;

/**
 * 全局唯一单据号生成器。
 * <p>格式：{@code <prefix><毫秒时间戳><4位随机>}，总长度可控、可读、全局唯一，
 * 满足微信 {@code out_trade_no ≤ 32} / {@code out_refund_no ≤ 64} 约束。
 *
 * <p>注意：时间戳毫秒 + 4 位随机数在单机 QPS<10万 量级碰撞概率极低；
 * 若未来需要严格无碰撞（多实例），可替换为雪花算法，接口不变。
 *
 * @author 蕴宇数字智创工作室
 */
@Component
public class OrderNoGenerator {

    /** 生成微信支付商户订单号（≤32 位）。prefix 建议用业务缩写，如 "err"。 */
    public String outTradeNo(String prefix) {
        return prefix + System.currentTimeMillis() + rand4();
    }

    /** 生成微信退款商户单号（≤64 位）。 */
    public String outRefundNo(String prefix) {
        return prefix + "R" + System.currentTimeMillis() + rand4();
    }

    /** 生成微信转账商户单号（≤32 位）。 */
    public String outBillNo(String prefix) {
        return prefix + "T" + System.currentTimeMillis() + rand4();
    }

    /** 内部展示单号（yf 开头，非微信约束，长一点无妨）。 */
    public String paymentNo() {
        return "yf" + System.currentTimeMillis() + rand4();
    }

    public String refundNo() {
        return "yfr" + System.currentTimeMillis() + rand4();
    }

    public String transferNo() {
        return "yft" + System.currentTimeMillis() + rand4();
    }

    private static String rand4() {
        return String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
