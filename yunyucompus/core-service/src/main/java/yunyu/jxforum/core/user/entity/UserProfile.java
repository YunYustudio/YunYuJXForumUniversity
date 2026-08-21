package yunyu.jxforum.core.user.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 用户扩展资料表（与用户 1:1，数据库设计文档 4.2）。
 * <p>拆表目的：主表只留登录/身份/状态，教育信息宽字段下沉，降低主表宽度与热点行大小。
 */
@Data
@TableName("yunyu_compus_core_user_profile")
public class UserProfile {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户 ID，唯一索引 uk_user_id 保证一人一行。 */
    private Long userId;

    private Long schoolId;

    private Long campusId;

    private Long collegeId;

    private Long majorId;

    private String studentId;

    private String className;

    private String education;

    private String enrollYear;

    private String grade;

    private String bio;

    /** 免费切换校区是否已用：0 未用 / 1 已用。 */
    private Integer campusSwitchFreeUsed;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
