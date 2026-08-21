package yunyu.jxforum.digital.activity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 活动（运营配置，低频写）。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_activity")
public class Activity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;
    private String subtitle;
    private String coverUrl;
    private String content;
    /** 类型：normal / checkin / vote / lottery。 */
    private String activityType;
    private Long startTime;
    private Long endTime;
    private String location;
    /** 最大人数（0=不限）。 */
    private Integer maxParticipants;
    /** 当前人数。 */
    private Integer currentParticipants;
    /** 状态：draft / published / ongoing / ended / cancelled。 */
    private String status;
    /** 参与奖励积分。 */
    private Integer rewardPoints;
    private Long schoolId;
    private Integer sort;
    private Integer enabled;
    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;
    private Long deletedAt;
}
