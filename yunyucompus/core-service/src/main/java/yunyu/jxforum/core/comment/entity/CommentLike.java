package yunyu.jxforum.core.comment.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 评论点赞（数据库设计文档 4.13），唯一索引 uk_comment_user，冗余 {@code post_id} 便于按帖统计。
 * <p>与帖子点赞同理：不声明 {@code deletedAt}，取消点赞走物理删除，
 * 否则软删行会一直占着唯一索引，用户再点赞必然报重复键。
 */
@Data
@TableName("yunyu_compus_core_comment_like")
public class CommentLike {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long commentId;

    private Long postId;

    private Long userId;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
}
