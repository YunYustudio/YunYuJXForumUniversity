package yunyu.jxforum.core.support.client;

/**
 * 微信 {@code jscode2session} 结果。
 *
 * @param openId     小程序内唯一用户标识
 * @param unionId    开放平台统一标识（未绑定开放平台时为 null）
 * @param sessionKey 会话密钥，<b>仅用于解密，不入库不出网</b>
 */
public record WxSession(String openId, String unionId, String sessionKey) {
}
