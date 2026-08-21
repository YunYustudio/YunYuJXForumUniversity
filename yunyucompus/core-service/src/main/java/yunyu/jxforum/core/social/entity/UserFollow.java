package yunyu.jxforum.core.social.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 关注关系（数据库设计文档 4.7）。唯一索引 uk_follower_following 防重复关注。
 * <p><b>刻意不声明 deletedAt 字段</b>：按 core-service 设计文档 2.3「取消关注物理删除」，
 * 若声明该字段会命中全局逻辑删除配置（logic-delete-field: deletedAt），
 * 软删后的行仍占用唯一索引，导致再次关注撞 uk_follower_following。
 */
@Data
@TableName("yunyu_compus_core_user_follow")
public class UserFollow {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关注者。 */
    private Long followerId;

    /** 被关注者。 */
    private Long followingId;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
}
