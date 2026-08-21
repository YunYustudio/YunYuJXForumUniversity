package yunyu.jxforum.digital.push.client;

import java.util.Map;

/**
 * 微信订阅消息下发。
 */
public interface WxSubscribeClient {

    /**
     * @param openid     接收者 openid
     * @param templateId 微信模板 ID
     * @param page       跳转页面，可空
     * @param data       模板数据（已按微信要求组织为 {@code {"thing1": {"value": "xxx"}}} 之前的扁平结构）
     */
    WxSendResult send(String openid, String templateId, String page, Map<String, Object> data);
}
