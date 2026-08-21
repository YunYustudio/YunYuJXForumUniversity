package yunyu.jxforum.core.comment.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 评论（数据库设计文档 4.10），支持楼中楼。
 * <p>层级约定（只有两层，不做无限嵌套）：
 * <ul>
 *   <li>一级评论：{@code parentId = null}，{@code rootId = null}；</li>
 *   <li>楼中楼回复：{@code rootId} 恒等于所属一级评论 ID，{@code parentId} 指向被直接回复的那条，
 *       {@code replyToUserId} 用于前端渲染「回复 @某人」。</li>
 * </ul>
 * 这样按 {@code idx_root_id} 一次就能捞出整层回复，不需要递归查询。
 */
@Data
@TableName("yunyu_compus_core_comment")
public class Comment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long postId;

    private Long parentId;

    private Long rootId;

    private Long replyToUserId;

    private Long authorId;

    private String content;

    private Integer likeCount;

    /** active / deleted。 */
    private String status;

    /** 内容安全状态：pass / review。 */
    private String auditStatus;

    private Long moderatedBy;

    private String moderationReason;

    private String sourceSystem;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
