package yunyu.jxforum.digital.push.feed.vo;

import java.util.List;

import lombok.Data;

/**
 * {@code GET /feed/customGroups} 响应。
 */
@Data
public class FeedCustomGroupsVO {

    private List<FeedGroupVO> groups;

    /** 待推送帖子总数（includeEmpty=false 时返回，用于运营概览）。 */
    private Long totalPosts;

    public FeedCustomGroupsVO(List<FeedGroupVO> groups, Long totalPosts) {
        this.groups = groups;
        this.totalPosts = totalPosts;
    }
}
