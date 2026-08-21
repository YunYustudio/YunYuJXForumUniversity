package yunyu.jxforum.digital.push.feed.vo;

import lombok.Data;

/**
 * 帖子完整详情（{@code GET /posts/{id}} 的 data 体，桌面推送助手「已推送」页用）。
 */
@Data
public class FeedPostDetail {

    private Long id;

    private String title;

    private String authorName;

    private Long createdAt;

    private Integer likeCount;

    private Integer commentCount;

    private Integer viewCount;

    private String boardName;

    private Long schoolId;

    private Long campusId;

    /** 正文全文。 */
    private String content;
}
