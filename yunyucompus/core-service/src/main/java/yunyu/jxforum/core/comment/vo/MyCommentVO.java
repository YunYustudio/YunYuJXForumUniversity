package yunyu.jxforum.core.comment.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.comment.entity.Comment;

/**
 * 我的评论列表项（个人中心「评论」Tab）。
 * <p>{@code postTitle} 由 Service 关联帖子补名，避免前端拿到 postId 还要逐个二次请求标题。
 */
@Data
@Schema(description = "我的评论项")
public class MyCommentVO {

    @Schema(description = "评论ID")
    private Long id;

    @Schema(description = "所属帖子ID")
    private Long postId;

    @Schema(description = "所属帖子标题")
    private String postTitle;

    @Schema(description = "评论内容")
    private String content;

    @Schema(description = "点赞数")
    private Integer likeCount;

    @Schema(description = "创建时间")
    private Long createdAt;

    public static MyCommentVO of(Comment comment) {
        MyCommentVO vo = new MyCommentVO();
        vo.setId(comment.getId());
        vo.setPostId(comment.getPostId());
        vo.setContent(comment.getContent());
        vo.setLikeCount(comment.getLikeCount());
        vo.setCreatedAt(comment.getCreatedAt());
        return vo;
    }
}