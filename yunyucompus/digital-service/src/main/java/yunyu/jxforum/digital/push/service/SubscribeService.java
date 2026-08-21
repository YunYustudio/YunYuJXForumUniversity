package yunyu.jxforum.digital.push.service;

import java.util.List;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.push.dto.SubscribeLogRequest;
import yunyu.jxforum.digital.push.dto.SubscribeSendRequest;
import yunyu.jxforum.digital.push.dto.SubscribeTemplateSaveRequest;
import yunyu.jxforum.digital.push.vo.SubscribeTemplateVO;
import yunyu.jxforum.digital.push.vo.UserSubscribeLogVO;

/**
 * 微信订阅消息服务。
 * <p>微信的规则是"一次授权一次下发"：用户在小程序点一次「允许」，服务端才有一次发送额度。
 * 因此 {@code user_subscribe_log} 既是流水也是<b>额度账本</b>——
 * 授权时落 {@code pending}，下发时消费最早的一条 pending 并置终态。
 */
public interface SubscribeService {

    /** 小程序端可订阅模板（仅启用）。 */
    List<SubscribeTemplateVO> enabledTemplates();

    /** 记录订阅授权结果：同意 → pending（+1 额度）；拒绝 → rejected（不占额度）。 */
    void logAuthorization(Long userId, SubscribeLogRequest request);

    /**
     * 下发订阅消息（内部接口，core → digital）。
     *
     * @return 是否明确下发成功；无额度 / 无模板 / 无 openid 均返回 false（不抛异常，不阻断调用方主流程）
     */
    boolean send(SubscribeSendRequest request);

    /* ---------- 管理后台 ---------- */

    PageResult<SubscribeTemplateVO> adminPageTemplates(int page, int size);

    SubscribeTemplateVO createTemplate(SubscribeTemplateSaveRequest request);

    SubscribeTemplateVO updateTemplate(Long id, SubscribeTemplateSaveRequest request);

    void removeTemplate(Long id);

    PageResult<UserSubscribeLogVO> adminPageLogs(Long userId, String subType, String sendStatus, int page, int size);
}
