package yunyu.jxforum.digital.push.client;

/**
 * 企业微信群推送（对接桌面推送助手，机器人 Webhook 渠道已下线）。
 */
public interface WecomPusherClient {

    /**
     * 向指定群发送一条文本消息。
     *
     * @param chatId  群名称 / 群 ID
     * @param content 消息正文
     */
    WxSendResult send(String chatId, String content);
}
