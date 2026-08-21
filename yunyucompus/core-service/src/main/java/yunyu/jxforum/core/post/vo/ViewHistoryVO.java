package yunyu.jxforum.core.post.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.user.vo.UserBriefVO;

@Data
@Schema(description = "最近 24 小时帖子浏览记录")
public class ViewHistoryVO {
    private Long postId;
    private Long boardId;
    private Long authorId;
    private UserBriefVO author;
    private String title;
    private String content;
    private String cover;
    private Integer likeCount;
    private Integer commentCount;
    private Long viewedAt;
}
