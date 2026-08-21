package yunyu.jxforum.digital.push.feed.vo;

import lombok.Data;

/**
 * 企微群绑定（桌面推送助手视角）。
 * <p>{@code groupName} 与 {@code chatId} 在后端等价（绑定表只存 chatId），这里把 chatId 也作为展示名透出。
 */
@Data
public class FeedGroupVO {

    private Long schoolId;

    private Long campusId;

    private String chatId;

    private String groupName;

    private String schoolName;

    private String campusName;

    private Boolean enabled;

    private Long pushFromAt;
}
