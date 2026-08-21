package yunyu.jxforum.core.payment.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 统一支付单（支付中心核心台账）。
 * <p>见 {@code sql/01_schema_core.sql} 4.21。金额单位：分(fen)。
 */
@Data
@TableName("yunyu_compus_core_payment_order")
public class PaymentOrder implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String paymentNo;

    private String outTradeNo;

    private String businessType;

    private Long businessId;

    private Long payerUserId;

    private String payerOpenid;

    private String channel;

    private Integer amountFen;

    private String currency;

    private String description;

    private String attach;

    private String status;

    private String transactionId;

    private Long paidAt;

    private Long expireAt;

    private Integer refundedFen;

    private String lastError;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
