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
 * 退款单台账。见 {@code sql/01_schema_core.sql} 4.22。金额单位：分(fen)。
 */
@Data
@TableName("yunyu_compus_core_payment_refund")
public class PaymentRefund implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String refundNo;

    private Long paymentOrderId;

    private String outTradeNo;

    private String outRefundNo;

    private String businessType;

    private Long businessId;

    private Long userId;

    private Integer totalFen;

    private Integer refundFen;

    private String reason;

    private String status;

    private String refundId;

    private Long successAt;

    private String failReason;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
