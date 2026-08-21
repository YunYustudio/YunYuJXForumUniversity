package yunyu.jxforum.core.post.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.post.entity.Post;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 后台帖子视图，比 C 端多出审核内幕字段（audit_detail / 处理人 / 处理原因）。
 */
@Data
@Schema(description = "后台帖子视图")
public class AdminPostVO {

    @Schema(description = "帖子ID")
    private Long id;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "正文全文")
    private String content;

    @Schema(description = "作者ID")
    private Long authorId;

    @Schema(description = "作者摘要")
    private UserBriefVO author;

    @Schema(description = "板块ID")
    private Long boardId;

    @Schema(description = "学校ID")
    private Long schoolId;

    @Schema(description = "校区ID")
    private Long campusId;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "内容安全状态")
    private String auditStatus;

    @Schema(description = "内容安全命中详情")
    private String auditDetail;

    @Schema(description = "点赞数")
    private Integer likeCount;

    @Schema(description = "评论数")
    private Integer commentCount;

    @Schema(description = "浏览数")
    private Integer viewCount;

    @Schema(description = "是否置顶")
    private Integer pinned;

    @Schema(description = "是否精选")
    private Integer featured;

    @Schema(description = "是否热门")
    private Integer trending;

    @Schema(description = "企微是否已推送")
    private Integer wecomPushed;

    @Schema(description = "处理人管理员ID")
    private Long moderatedBy;

    @Schema(description = "处理原因")
    private String moderationReason;

    @Schema(description = "处理时间")
    private Long moderatedAt;

    @Schema(description = "创建时间")
    private Long createdAt;

    public static AdminPostVO of(Post post) {
        AdminPostVO vo = new AdminPostVO();
        vo.setId(post.getId());
        vo.setTitle(post.getTitle());
        vo.setContent(post.getContent());
        vo.setAuthorId(post.getAuthorId());
        vo.setBoardId(post.getBoardId());
        vo.setSchoolId(post.getSchoolId());
        vo.setCampusId(post.getCampusId());
        vo.setStatus(post.getStatus());
        vo.setAuditStatus(post.getAuditStatus());
        vo.setAuditDetail(post.getAuditDetail());
        vo.setLikeCount(post.getLikeCount());
        vo.setCommentCount(post.getCommentCount());
        vo.setViewCount(post.getViewCount());
        vo.setPinned(post.getPinned());
        vo.setFeatured(post.getFeatured());
        vo.setTrending(post.getTrending());
        vo.setWecomPushed(post.getWecomPushed());
        vo.setModeratedBy(post.getModeratedBy());
        vo.setModerationReason(post.getModerationReason());
        vo.setModeratedAt(post.getModeratedAt());
        vo.setCreatedAt(post.getCreatedAt());
        return vo;
    }
}
