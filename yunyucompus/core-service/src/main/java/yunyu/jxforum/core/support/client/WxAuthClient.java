package yunyu.jxforum.core.support.client;

/**
 * 微信登录凭证换取会话（jscode2session）。
 * <p>抽象成接口是为了让 Service 层可单测、也便于后续换成第三方托管或加缓存。
 */
public interface WxAuthClient {

    /**
     * @param code 小程序 {@code wx.login()} 返回的临时凭证
     * @return 会话信息；失败抛 {@code BizException}
     */
    WxSession code2Session(String code);
}
