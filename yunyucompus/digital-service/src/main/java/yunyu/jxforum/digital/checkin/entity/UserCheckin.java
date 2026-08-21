package yunyu.jxforum.digital.checkin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 用户签到（每人每天一条，uk_user_date）。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_user_checkin")
public class UserCheckin {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    /** 签到日期 yyyy-MM-dd。 */
    private String checkinDate;

    /** 连续天数。 */
    private Integer streakDays;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
}
