package yunyu.jxforum.digital.push.feed.vo;

import lombok.Data;

/**
 * 帖子摘要（桌面推送助手拉取列表用：未推送 / 某群待推 / 已推送）。
 */
@Data
public class FeedPostVO {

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

    /** 正文摘要（列表场景不带全文）。 */
    private String content;
}
