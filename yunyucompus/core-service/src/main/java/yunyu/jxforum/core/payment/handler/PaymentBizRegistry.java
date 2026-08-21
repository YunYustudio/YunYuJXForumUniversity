package yunyu.jxforum.core.payment.handler;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

/**
 * 业务处理器注册表：启动时把所有 {@link PaymentBizHandler} 按 businessType 建索引。
 *
 * <p>找不到处理器时<b>直接 fail-fast 抛异常</b>——未注册的业务类型意味着配置缺失，资金台账虽已落库，
 * 但业务事件不该被静默吞掉（曾因 NOOP 静默导致资金事件丢失、问题难以排查）。入口（createPayment /
 * createTransfer / refund）遇到未注册类型会立即报错返回，把问题暴露在调用方而非回调里。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentBizRegistry {

    private final List<PaymentBizHandler> handlers;

    private final Map<String, PaymentBizHandler> index = new HashMap<>();

    @PostConstruct
    void init() {
        for (PaymentBizHandler handler : handlers) {
            PaymentBizHandler exists = index.put(handler.businessType(), handler);
            if (exists != null) {
                throw new IllegalStateException("支付业务处理器重复注册 businessType=" + handler.businessType());
            }
        }
        log.info("[PAY-CENTER] 已注册业务处理器 {}", index.keySet());
    }

    public PaymentBizHandler resolve(String businessType) {
        PaymentBizHandler handler = index.get(businessType);
        if (handler == null) {
            throw new BizException(ResultCode.COMMON_BIZ_NOT_SUPPORTED,
                    "未注册的业务处理器 businessType=" + businessType + "，请检查支付业务处理器配置");
        }
        return handler;
    }
}
