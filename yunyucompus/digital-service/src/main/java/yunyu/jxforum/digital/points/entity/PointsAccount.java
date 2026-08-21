package yunyu.jxforum.digital.points.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 积分账户（一人一行）。
 * <p>乐观锁 {@code version} 防并发扣减；{@code balance} 当前余额、{@code frozen} 兑换冻结中。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_points_account")
public class PointsAccount {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 ID（唯一）。 */
    private Long userId;

    /** 累计获得。 */
    private Integer totalEarned;

    /** 累计消耗。 */
    private Integer totalSpent;

    /** 当前余额。 */
    private Integer balance;

    /** 冻结积分（兑换优惠券等占用中）。 */
    private Integer frozen;

    /** 乐观锁版本。 */
    private Integer version;

    /** 来源系统。 */
    private String sourceSystem;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
