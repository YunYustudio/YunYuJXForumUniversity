package yunyu.jxforum.digital.coupon.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 用户优惠券（领取后一条，核销后置 used）。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_user_coupon")
public class UserCoupon {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long templateId;

    /** 状态：available / used / expired。 */
    private String status;

    /** 使用订单 ID（核销时回填）。 */
    private Long orderId;

    /** 领取时间。 */
    private Long receivedAt;

    /** 使用时间。 */
    private Long usedAt;

    /** 过期时间。 */
    private Long expiredAt;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
