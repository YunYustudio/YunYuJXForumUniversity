package yunyu.jxforum.core.comment.vo;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.comment.entity.Comment;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 评论视图。一级评论会带上前若干条楼中楼预览（{@code replies}）与总回复数（{@code replyCount}），
 * 前端点「查看全部回复」再调 {@code /api/comment/{rootId}/replies} 翻页。
 */
@Data
@Schema(description = "评论")
public class CommentVO {

    @Schema(description = "评论ID")
    private Long id;

    @Schema(description = "帖子ID")
    private Long postId;

    @Schema(description = "父评论ID")
    private Long parentId;

    @Schema(description = "根评论ID；一级评论为 null")
    private Long rootId;

    @Schema(description = "作者ID")
    private Long authorId;

    @Schema(description = "作者摘要")
    private UserBriefVO author;

    @Schema(description = "被回复用户ID")
    private Long replyToUserId;

    @Schema(description = "被回复用户摘要")
    private UserBriefVO replyToUser;

    @Schema(description = "内容")
    private String content;

    @Schema(description = "点赞数")
    private Integer likeCount;

    @Schema(description = "创建时间")
    private Long createdAt;

    @Schema(description = "当前用户是否已点赞")
    private Boolean liked = false;

    @Schema(description = "当前用户是否为作者（决定是否显示删除按钮）")
    private Boolean owner = false;

    @Schema(description = "是否处于人工复核中：true 表示仅作者自己可见，审核通过后其他人才看得到")
    private Boolean auditing = false;

    @Schema(description = "楼中楼回复预览，仅一级评论有值")
    private List<CommentVO> replies;

    @Schema(description = "楼中楼回复总数，仅一级评论有值")
    private Integer replyCount;

    public static CommentVO of(Comment comment) {
        CommentVO vo = new CommentVO();
        vo.setId(comment.getId());
        vo.setPostId(comment.getPostId());
        vo.setParentId(comment.getParentId());
        vo.setRootId(comment.getRootId());
        vo.setAuthorId(comment.getAuthorId());
        vo.setReplyToUserId(comment.getReplyToUserId());
        vo.setContent(comment.getContent());
        vo.setLikeCount(comment.getLikeCount());
        vo.setCreatedAt(comment.getCreatedAt());
        return vo;
    }
}
