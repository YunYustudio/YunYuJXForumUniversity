package yunyu.jxforum.core.content.service;

/**
 * 内容安全统一入口：微信内容安全 API → 本地过滤引擎（core-service 设计文档 3.1 发帖流程）。
 * <p>帖子、评论、跑腿评价的 UGC 文本统一走这里，避免各模块各写一套判定。
 */
public interface ContentAuditService {

    /**
     * 检测并给出处置建议。
     *
     * @param text   待检测文本（标题+正文可拼接后传入）
     * @param scope  {@code CoreConstants.FILTER_SCOPE_POST} / {@code FILTER_SCOPE_COMMENT}
     * @param openId 发布者 openid，用于微信内容安全接口；为空时跳过微信检测
     */
    AuditDecision audit(String text, String scope, String openId);
}
