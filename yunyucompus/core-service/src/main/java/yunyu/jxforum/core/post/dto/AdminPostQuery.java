package yunyu.jxforum.core.post.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 管理后台帖子检索入参。
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "后台帖子检索入参")
public class AdminPostQuery extends PageQuery {

    @Schema(description = "帖子 ID 精确筛选（下拉选帖子后按 ID 查询）")
    private Long id;

    @Schema(description = "标题关键词")
    private String keyword;

    @Schema(description = "状态：published/pending/blocked/deleted")
    private String status;

    @Schema(description = "内容安全状态：pass/pending/blocked/review")
    private String auditStatus;

    @Schema(description = "板块ID")
    private Long boardId;

    @Schema(description = "学校ID")
    private Long schoolId;

    @Schema(description = "校区ID")
    private Long campusId;

    @Schema(description = "作者用户ID")
    private Long authorId;
}
