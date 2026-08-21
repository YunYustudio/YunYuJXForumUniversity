package yunyu.jxforum.core.payment.mapper;

import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import yunyu.jxforum.core.payment.entity.PaymentRefund;

/** 退款单台账 Mapper。 */
@Mapper
public interface PaymentRefundMapper extends BaseMapper<PaymentRefund> {

    /** 取对账中退款单（processing/abnormal，非终态）。 */
    @Select("""
            SELECT * FROM yunyu_compus_core_payment_refund
            WHERE status IN ('processing','abnormal')
            ORDER BY id ASC
            LIMIT #{limit}
            """)
    List<PaymentRefund> selectPending(@Param("limit") int limit);
}
