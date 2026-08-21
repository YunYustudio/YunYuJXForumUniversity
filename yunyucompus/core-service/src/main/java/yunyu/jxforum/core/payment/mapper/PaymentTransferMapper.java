package yunyu.jxforum.core.payment.mapper;

import java.util.List;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import yunyu.jxforum.core.payment.entity.PaymentTransfer;

/** 商家转账台账 Mapper。 */
@Mapper
public interface PaymentTransferMapper extends BaseMapper<PaymentTransfer> {

    /** 取对账中转账单（accepted/processing/waiting_user_confirm，非终态）。 */
    @Select("""
            SELECT * FROM yunyu_compus_core_payment_transfer
            WHERE status IN ('accepted','processing','waiting_user_confirm')
            ORDER BY id ASC
            LIMIT #{limit}
            """)
    List<PaymentTransfer> selectPending(@Param("limit") int limit);
}
