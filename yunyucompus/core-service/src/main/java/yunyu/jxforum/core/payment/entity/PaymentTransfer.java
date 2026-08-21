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
 * 商家转账台账。见 {@code sql/01_schema_core.sql} 4.23。金额单位：分(fen)。
 * <p>{@code packageInfo} 持久化后，前端在用户确认收款时透传给 {@code wx.requestMerchantTransfer}。
 */
@Data
@TableName("yunyu_compus_core_payment_transfer")
public class PaymentTransfer implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String transferNo;

    private String outBillNo;

    private String businessType;

    private Long businessId;

    private Long payerUserId;

    private Long payeeUserId;

    private String payeeOpenid;

    private Integer amountFen;

    private String remark;

    private String sceneId;

    private String status;

    private String transferBillNo;

    private String packageInfo;

    private String failReason;

    private Long successAt;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
