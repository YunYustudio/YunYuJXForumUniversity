package yunyu.jxforum.core.post.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 帖子点赞（数据库设计文档 4.11），唯一索引 uk_post_user。
 * <p><b>刻意不声明 {@code deletedAt}</b>：全局逻辑删除会把取消点赞变成软删，
 * 而软删的行依然占着唯一索引，用户再点赞就会撞 uk_post_user。
 * 取消点赞按设计文档走物理删除，语义也更干净。
 */
@Data
@TableName("yunyu_compus_core_post_like")
public class PostLike {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long postId;

    private Long userId;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
}
