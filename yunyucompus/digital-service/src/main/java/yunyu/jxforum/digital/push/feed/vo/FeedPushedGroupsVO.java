package yunyu.jxforum.digital.push.feed.vo;

import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * {@code POST /feed/pushedGroups} 响应：帖子ID → 已推送的群 chatId 列表。
 */
@Data
public class FeedPushedGroupsVO {

    private Map<Long, List<String>> pushedGroups;

    public FeedPushedGroupsVO(Map<Long, List<String>> pushedGroups) {
        this.pushedGroups = pushedGroups;
    }
}
