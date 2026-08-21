package yunyu.jxforum.core.post.vo;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.post.entity.Post;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 帖子详情（设计文档 3.1：详情 + 作者摘要 + 点赞收藏状态）。
 * <p>不含审核内幕字段（audit_detail / moderated_by / moderation_reason），那些只给后台看。
 */
@Data
@Schema(description = "帖子详情")
public class PostDetailVO {

    @Schema(description = "帖子ID")
    private Long id;

    @Schema(description = "板块ID")
    private Long boardId;

    @Schema(description = "板块标题")
    private String boardTitle;

    @Schema(description = "作者ID")
    private Long authorId;

    @Schema(description = "作者摘要")
    private UserBriefVO author;

    @Schema(description = "学校ID")
    private Long schoolId;

    @Schema(description = "校区ID")
    private Long campusId;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "正文全文")
    private String content;

    @Schema(description = "图片列表")
    private List<String> images;

    @Schema(description = "联系方式类型")
    private String contactType;

    @Schema(description = "联系方式内容")
    private String contactValue;

    @Schema(description = "点赞数")
    private Integer likeCount;

    @Schema(description = "评论数")
    private Integer commentCount;

    @Schema(description = "浏览数")
    private Integer viewCount;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "审核/打回原因（仅作者本人可见）")
    private String moderationReason;

    @Schema(description = "是否置顶")
    private Boolean pinned;

    @Schema(description = "是否精选")
    private Boolean featured;

    @Schema(description = "是否热门")
    private Boolean trending;

    @Schema(description = "创建时间")
    private Long createdAt;

    @Schema(description = "当前用户是否已点赞")
    private Boolean liked = false;

    @Schema(description = "当前用户是否已收藏")
    private Boolean favorited = false;

    @Schema(description = "当前用户是否为作者")
    private Boolean owner = false;

    public static PostDetailVO of(Post post) {
        PostDetailVO vo = new PostDetailVO();
        vo.setId(post.getId());
        vo.setBoardId(post.getBoardId());
        vo.setAuthorId(post.getAuthorId());
        vo.setSchoolId(post.getSchoolId());
        vo.setCampusId(post.getCampusId());
        vo.setTitle(post.getTitle());
        vo.setContent(post.getContent());
        vo.setImages(post.getImages());
        vo.setContactType(post.getContactType());
        vo.setContactValue(post.getContactValue());
        vo.setLikeCount(post.getLikeCount());
        vo.setCommentCount(post.getCommentCount());
        vo.setViewCount(post.getViewCount());
        vo.setStatus(post.getStatus());
        vo.setPinned(flag(post.getPinned()));
        vo.setFeatured(flag(post.getFeatured()));
        vo.setTrending(flag(post.getTrending()));
        vo.setCreatedAt(post.getCreatedAt());
        return vo;
    }

    private static Boolean flag(Integer value) {
        return value != null && value == 1;
    }
}
