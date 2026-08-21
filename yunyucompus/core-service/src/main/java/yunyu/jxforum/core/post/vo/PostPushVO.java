package yunyu.jxforum.core.post.vo;

import lombok.Data;

/**
 * 帖子推送摘要（供 digital-service 企微推送组装消息用）。
 * <p>只暴露推送需要的字段，不带正文全文与图片，避免内部接口变成"全量导出口"。
 */
@Data
public class PostPushVO {

    private Long id;

    private Long boardId;

    private Long authorId;

    private String authorNickname;

    /** 作者昵称（推送消息展示用，等价于 authorNickname）。 */
    private String authorName;

    private Long schoolId;

    private Long campusId;

    private String title;

    /** 正文摘要（截断）。 */
    private String summary;

    /** 板块名称（推送消息 / 桌面助手展示用）。 */
    private String boardName;

    private Integer likeCount;

    private Integer commentCount;

    private Integer viewCount;

    private Long createdAt;
}
