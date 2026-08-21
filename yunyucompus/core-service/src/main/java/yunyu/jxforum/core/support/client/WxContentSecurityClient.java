package yunyu.jxforum.core.support.client;

/**
 * 微信内容安全检测（msgSecCheck v2）。
 * <p>发帖/评论链路的第一道闸门，通过后才走本地过滤引擎（core-service 设计文档 3.1）。
 */
public interface WxContentSecurityClient {

    /** 检测建议。 */
    enum Suggest {
        /** 正常内容。 */
        PASS,
        /** 建议人工复审。 */
        REVIEW,
        /** 明确违规，直接拦截。 */
        RISKY
    }

    /**
     * 文本检测。
     *
     * @param content 待检测文本
     * @param openId  内容发布者 openid（微信要求传入，用于风控画像）
     * @return 检测建议；未启用或调用异常时返回 {@link Suggest#PASS}（不因外部依赖抖动阻断发帖）
     */
    Suggest checkText(String content, String openId);

    /** 上传存储前同步检测图片；违规或 strict 模式服务异常时抛业务异常。 */
    void checkImage(byte[] imageData, String contentType, String openId);
}
