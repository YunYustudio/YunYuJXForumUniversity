package yunyu.jxforum.core.payment.mapper;

import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import yunyu.jxforum.core.payment.entity.PaymentOrder;

/** 统一支付单台账 Mapper。 */
@Mapper
public interface PaymentOrderMapper extends BaseMapper<PaymentOrder> {

    /**
     * 取待对账支付单：未终态且已超 {@code expireAt}（或 expireAt 为空且 createdAt 超过兜底窗口）。
     * 用于定时关单，避免用户超时未付款后订单永久悬挂。
     */
    @Select("""
            SELECT * FROM yunyu_compus_core_payment_order
            WHERE status IN ('created','paying')
              AND (expire_at IS NOT NULL AND expire_at <= #{now}
                   OR expire_at IS NULL AND created_at <= #{now} - 1800000)
            ORDER BY id ASC
            LIMIT #{limit}
            """)
    List<PaymentOrder> selectPending(@Param("now") long now, @Param("limit") int limit);
}
