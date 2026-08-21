package yunyu.jxforum.core.post.vo;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.post.entity.Post;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 帖子列表项（信息流 / 热榜 / 我的帖子）。
 * <p>{@code author}、{@code liked}、{@code favorited} 由 Service 批量回填，避免逐条查库。
 */
@Data
@Schema(description = "帖子列表项")
public class PostVO {

    @Schema(description = "帖子ID")
    private Long id;

    @Schema(description = "板块ID")
    private Long boardId;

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

    @Schema(description = "正文摘要（列表页截断）")
    private String summary;

    @Schema(description = "图片列表")
    private List<String> images;

    @Schema(description = "点赞数")
    private Integer likeCount;

    @Schema(description = "评论数")
    private Integer commentCount;

    @Schema(description = "浏览数")
    private Integer viewCount;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "审核/打回原因（作者本人在「我的帖子」可见）")
    private String moderationReason;

    @Schema(description = "是否置顶")
    private Boolean pinned;

    @Schema(description = "是否精选")
    private Boolean featured;

    @Schema(description = "是否热门")
    private Boolean trending;

    @Schema(description = "最后评论时间")
    private Long lastCommentAt;

    @Schema(description = "创建时间")
    private Long createdAt;

    @Schema(description = "当前用户是否已点赞；游客恒为 false")
    private Boolean liked = false;

    @Schema(description = "当前用户是否已收藏；游客恒为 false")
    private Boolean favorited = false;

    /** 列表页正文摘要长度，超出截断，减少信息流报文体积。 */
    private static final int SUMMARY_LIMIT = 120;

    public static PostVO of(Post post) {
        if (post == null) {
            return null;
        }
        PostVO vo = new PostVO();
        vo.setId(post.getId());
        vo.setBoardId(post.getBoardId());
        vo.setAuthorId(post.getAuthorId());
        vo.setSchoolId(post.getSchoolId());
        vo.setCampusId(post.getCampusId());
        vo.setTitle(post.getTitle());
        vo.setSummary(summarize(post.getContent()));
        vo.setImages(post.getImages());
        vo.setLikeCount(post.getLikeCount());
        vo.setCommentCount(post.getCommentCount());
        vo.setViewCount(post.getViewCount());
        vo.setStatus(post.getStatus());
        vo.setModerationReason(post.getModerationReason());
        vo.setPinned(flag(post.getPinned()));
        vo.setFeatured(flag(post.getFeatured()));
        vo.setTrending(flag(post.getTrending()));
        vo.setLastCommentAt(post.getLastCommentAt());
        vo.setCreatedAt(post.getCreatedAt());
        return vo;
    }

    private static String summarize(String content) {
        if (content == null) {
            return null;
        }
        String plain = content.replaceAll("\\s+", " ").trim();
        return plain.length() <= SUMMARY_LIMIT ? plain : plain.substring(0, SUMMARY_LIMIT) + "…";
    }

    private static Boolean flag(Integer value) {
        return value != null && value == 1;
    }
}
