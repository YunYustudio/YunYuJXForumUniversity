package yunyu.jxforum.core.comment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 后台评论检索入参。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "后台评论检索入参")
public class AdminCommentQuery extends PageQuery {

    @Schema(description = "评论 ID 精确筛选（下拉选评论后按 ID 查询）")
    private Long id;

    @Schema(description = "内容关键词")
    private String keyword;

    @Schema(description = "帖子ID")
    private Long postId;

    @Schema(description = "作者用户ID")
    private Long authorId;

    @Schema(description = "状态：active / deleted")
    private String status;

    @Schema(description = "内容安全状态：pass / review")
    private String auditStatus;
}
