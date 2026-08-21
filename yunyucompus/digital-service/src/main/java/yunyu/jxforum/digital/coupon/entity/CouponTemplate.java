package yunyu.jxforum.digital.coupon.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 优惠券模板（运营配置，低频写）。
 * <p>claim/used 统计走原子 UPDATE，防并发超领。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_coupon_template")
public class CouponTemplate {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 券名称。 */
    private String name;

    /** 类型：fixed-满减 / percent-折扣 / free-免单。 */
    private String couponType;

    /** 优惠金额(分)，fixed 用。 */
    private Integer discountFen;

    /** 折扣比例(%)，percent 用。 */
    private Integer discountPct;

    /** 最低订单金额(分)。 */
    private Integer minOrderFen;

    /** 最大优惠(分)，percent 用。 */
    private Integer maxDiscountFen;

    /** 发放总量（0=不限）。 */
    private Integer totalCount;

    /** 已领取。 */
    private Integer claimedCount;

    /** 已使用。 */
    private Integer usedCount;

    /** 每人限领。 */
    private Integer perUserLimit;

    /** 兑换所需积分。 */
    private Integer pointsRequired;

    /** 范围：errand / all。 */
    private String scope;

    /** 生效时间(ms)。 */
    private Long startTime;

    /** 失效时间(ms)。 */
    private Long endTime;

    /** 状态：active / paused / ended。 */
    private String status;

    /** 使用说明。 */
    private String description;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
