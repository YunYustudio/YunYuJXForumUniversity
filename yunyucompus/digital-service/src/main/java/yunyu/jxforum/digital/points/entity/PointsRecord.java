package yunyu.jxforum.digital.points.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 积分明细（只追加流水）。
 * <p>type: earn/spend/freeze/unfreeze/expire/admin_adjust；source 记录业务来源（checkin/post/comment/exchange_coupon...）。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_points_record")
public class PointsRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** earn/spend/freeze/unfreeze/expire/admin_adjust。 */
    private String type;

    /** 业务来源：checkin/post/comment/exchange_coupon/reward/admin 等。 */
    private String source;

    /** 变动量（正增负减）。 */
    private Integer amount;

    /** 变动后余额快照。 */
    private Integer balanceAfter;

    private String description;

    /** 关联业务 ID（订单号 / 活动 ID 等）。 */
    private String refId;

    /** 到期时间（null=永不过期）。 */
    private Long expiryTime;

    /** 是否已过期。 */
    private Integer expired;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
}
