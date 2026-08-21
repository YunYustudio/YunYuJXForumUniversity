package yunyu.jxforum.digital.push.feed.dto;

import lombok.Data;

/**
 * {@code POST /feed/groupBindings/sync} 单条群绑定。
 */
@Data
public class FeedGroupSyncReq {

    /** 群显示名（后端仅持久化 chatId，透出用）。 */
    private String groupName;

    private Long schoolId;

    private Long campusId;

    /** 企微群标识（唯一绑定键之一）。 */
    private String chatId;

    private Boolean enabled;

    private Long pushFromAt;

    /** 渠道，缺省 wecom_pusher。 */
    private String channel;
}
