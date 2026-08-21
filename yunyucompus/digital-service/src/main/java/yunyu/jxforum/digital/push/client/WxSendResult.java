package yunyu.jxforum.digital.push.client;

/**
 * 微信 / 推送助手统一返回。
 *
 * @param success  是否明确成功
 * @param uncertain 结果不确定（网络超时等），去重时按"已发送"处理，避免重复刷屏
 * @param errcode  错误码
 * @param errmsg   错误描述
 * @param raw      原始响应文本（截断后落库）
 */
public record WxSendResult(boolean success, boolean uncertain, Integer errcode, String errmsg, String raw) {

    public static WxSendResult ok(String raw) {
        return new WxSendResult(true, false, 0, "ok", raw);
    }

    public static WxSendResult fail(Integer errcode, String errmsg, String raw) {
        return new WxSendResult(false, false, errcode, errmsg, raw);
    }

    /** 结果不确定：不能判定失败，也不能重发。 */
    public static WxSendResult uncertain(String errmsg) {
        return new WxSendResult(false, true, null, errmsg, null);
    }
}
