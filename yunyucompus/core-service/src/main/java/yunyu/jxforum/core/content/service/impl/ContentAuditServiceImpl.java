package yunyu.jxforum.core.content.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.core.content.service.AuditDecision;
import yunyu.jxforum.core.content.service.ContentAuditService;
import yunyu.jxforum.core.content.service.FilterEngine;
import yunyu.jxforum.core.content.service.FilterResult;
import yunyu.jxforum.core.support.client.WxContentSecurityClient;
import yunyu.jxforum.core.support.config.SysConfigReader;
import yunyu.jxforum.core.support.constant.CoreConstants;

/**
 * 内容安全判定实现，严格按设计文档 3.1 的顺序：
 * <pre>
 * 微信内容安全 → risky   → blocked（拦截发布）
 *              → review  → review（待人工审核）
 *              → pass    → 本地过滤引擎
 *                            block   → blocked
 *                            review  → review
 *                            replace → pass（内容替换后发布）
 *                            pass    → pass
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ContentAuditServiceImpl implements ContentAuditService {

    private final WxContentSecurityClient wxContentSecurityClient;
    private final FilterEngine filterEngine;
    private final SysConfigReader sysConfigReader;

    @Override
    public AuditDecision audit(String text, String scope, String openId) {
        if (!StringUtils.hasText(text)) {
            return AuditDecision.pass(text);
        }
        // 后台关闭文本检测时，测试/本地环境完全跳过 UGC 文本审核链路。
        if (!sysConfigReader.getBoolean("ugcTextCheckEnabled", true)) {
            return AuditDecision.pass(text);
        }
        WxContentSecurityClient.Suggest suggest = wxContentSecurityClient.checkText(text, openId);
        if (suggest == WxContentSecurityClient.Suggest.RISKY) {
            return new AuditDecision(CoreConstants.AUDIT_BLOCKED, text, "{\"source\":\"wx\",\"suggest\":\"risky\"}");
        }
        if (suggest == WxContentSecurityClient.Suggest.REVIEW) {
            return new AuditDecision(CoreConstants.AUDIT_REVIEW, text, "{\"source\":\"wx\",\"suggest\":\"review\"}");
        }
        FilterResult result = filterEngine.check(text, scope);
        if (result.blocked()) {
            return new AuditDecision(CoreConstants.AUDIT_BLOCKED, result.text(), result.detail());
        }
        if (result.needReview()) {
            return new AuditDecision(CoreConstants.AUDIT_REVIEW, result.text(), result.detail());
        }
        if (result.replaced()) {
            log.debug("[AUDIT] 命中替换规则 rule={}", result.ruleName());
            return new AuditDecision(CoreConstants.AUDIT_PASS, result.text(), result.detail());
        }
        return AuditDecision.pass(result.text());
    }
}
