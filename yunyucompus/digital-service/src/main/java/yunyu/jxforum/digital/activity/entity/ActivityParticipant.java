package yunyu.jxforum.digital.activity.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 活动参与（uk_activity_user 防重复报名）。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_activity_participant")
public class ActivityParticipant {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long activityId;
    private Long userId;
    /** 状态：joined / cancelled。 */
    private String status;
    private Long joinedAt;
    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
}
