package yunyu.jxforum.core.post.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 帖子收藏（数据库设计文档 4.12），唯一索引 uk_user_post。
 * <p>同 {@link PostLike}：不声明 {@code deletedAt}，取消收藏物理删除，避免软删行占用唯一索引。
 */
@Data
@TableName("yunyu_compus_core_post_favorite")
public class PostFavorite {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long postId;

    private Long userId;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
}
