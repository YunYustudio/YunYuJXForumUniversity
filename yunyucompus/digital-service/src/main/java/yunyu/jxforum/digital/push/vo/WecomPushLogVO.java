package yunyu.jxforum.digital.push.vo;

import lombok.Data;
import yunyu.jxforum.digital.push.entity.WecomPushLog;

/**
 * 企微推送流水出参。
 */
@Data
public class WecomPushLogVO {

    private Long id;
    private String channel;
    private String status;
    private Long postId;
    private String chatId;
    private String title;
    private String errorMessage;
    private Long createdAt;

    public static WecomPushLogVO of(WecomPushLog log) {
        if (log == null) {
            return null;
        }
        WecomPushLogVO vo = new WecomPushLogVO();
        vo.setId(log.getId());
        vo.setChannel(log.getChannel());
        vo.setStatus(log.getStatus());
        vo.setPostId(log.getPostId());
        vo.setChatId(log.getChatId());
        vo.setTitle(log.getTitle());
        vo.setErrorMessage(log.getErrorMessage());
        vo.setCreatedAt(log.getCreatedAt());
        return vo;
    }
}
