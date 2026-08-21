package yunyu.jxforum.digital.push.feed.dto;

import lombok.Data;

/**
 * {@code POST /feed/pushLog} 单条推送流水回写。
 */
@Data
public class FeedPushLogReq {

    private Long postId;

    private String chatId;

    /** 渠道，缺省 wecom_pusher。 */
    private String channel;

    /** success / failed / error（error = 结果不确定，按已发送处理）。 */
    private String status;

    private String title;

    private String errorMessage;

    private String reason;
}
