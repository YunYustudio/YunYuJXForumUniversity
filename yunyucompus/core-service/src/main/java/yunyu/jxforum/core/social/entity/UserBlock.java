package yunyu.jxforum.core.social.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 拉黑关系（数据库设计文档 4.8）。唯一索引 uk_blocker_blocked 防重复拉黑。
 * <p>同 {@link UserFollow}，取消拉黑物理删除，故不声明 deletedAt。
 */
@Data
@TableName("yunyu_compus_core_user_block")
public class UserBlock {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 拉黑者。 */
    private Long blockerId;

    /** 被拉黑者。 */
    private Long blockedId;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
}
