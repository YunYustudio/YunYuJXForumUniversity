package yunyu.jxforum.core.comment.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.comment.entity.Comment;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 后台评论视图：比 C 端多出审核与处理痕迹字段。
 */
@Data
@Schema(description = "后台评论")
public class AdminCommentVO {

    @Schema(description = "评论ID")
    private Long id;

    @Schema(description = "帖子ID")
    private Long postId;

    @Schema(description = "父评论ID")
    private Long parentId;

    @Schema(description = "根评论ID")
    private Long rootId;

    @Schema(description = "作者ID")
    private Long authorId;

    @Schema(description = "作者摘要")
    private UserBriefVO author;

    @Schema(description = "内容")
    private String content;

    @Schema(description = "点赞数")
    private Integer likeCount;

    @Schema(description = "状态：active / deleted")
    private String status;

    @Schema(description = "内容安全状态")
    private String auditStatus;

    @Schema(description = "处理人管理员ID")
    private Long moderatedBy;

    @Schema(description = "处理原因")
    private String moderationReason;

    @Schema(description = "创建时间")
    private Long createdAt;

    @Schema(description = "更新时间")
    private Long updatedAt;

    public static AdminCommentVO of(Comment comment) {
        AdminCommentVO vo = new AdminCommentVO();
        vo.setId(comment.getId());
        vo.setPostId(comment.getPostId());
        vo.setParentId(comment.getParentId());
        vo.setRootId(comment.getRootId());
        vo.setAuthorId(comment.getAuthorId());
        vo.setContent(comment.getContent());
        vo.setLikeCount(comment.getLikeCount());
        vo.setStatus(comment.getStatus());
        vo.setAuditStatus(comment.getAuditStatus());
        vo.setModeratedBy(comment.getModeratedBy());
        vo.setModerationReason(comment.getModerationReason());
        vo.setCreatedAt(comment.getCreatedAt());
        vo.setUpdatedAt(comment.getUpdatedAt());
        return vo;
    }
}
