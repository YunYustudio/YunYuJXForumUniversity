package yunyu.jxforum.core.runner.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 跑腿员档案（数据库设计文档 4.18）。一人一行，认证状态 + 接单统计。
 * <p>包含<b>校园认证</b>（certify_status）和<b>实名认证</b>（realname_status / identity_*）。
 */
@Data
@TableName("yunyu_compus_core_runner_profile")
public class RunnerProfile {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** none/submitted/approved/rejected/deactivated。 */
    private String certifyStatus;

    private Long schoolId;

    private Long campusId;

    private String studentId;

    /** 实名状态：none/submitted/approved/rejected。 */
    private String realnameStatus;

    /** 实名姓名（核验后）。 */
    private String identityName;

    /** 身份证后4位（脱敏）。 */
    private String identityIdLast4;

    private Integer totalOrders;

    private Integer totalCompleted;

    private Integer totalCancelled;

    private String rejectReason;

    private Long certifiedAt;

    private Integer version;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
