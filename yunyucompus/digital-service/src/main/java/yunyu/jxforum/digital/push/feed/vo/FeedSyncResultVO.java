package yunyu.jxforum.digital.push.feed.vo;

import lombok.Data;

/**
 * {@code POST /feed/groupBindings/sync} 响应。
 */
@Data
public class FeedSyncResultVO {

    private int synced;

    private int skipped;

    public FeedSyncResultVO(int synced, int skipped) {
        this.synced = synced;
        this.skipped = skipped;
    }
}
