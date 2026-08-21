package yunyu.jxforum.core.content.service;

import yunyu.jxforum.core.support.constant.CoreConstants;

/**
 * 内容安全综合判定结果（微信内容安全 + 本地过滤引擎）。
 *
 * @param auditStatus 写入 {@code audit_status}：pass / review / blocked
 * @param text        最终入库文本（命中 replace 规则时为替换后的内容）
 * @param detail      写入 {@code audit_detail} 的命中说明，可为 null
 */
public record AuditDecision(String auditStatus, String text, String detail) {

    public static AuditDecision pass(String text) {
        return new AuditDecision(CoreConstants.AUDIT_PASS, text, null);
    }

    public boolean blocked() {
        return CoreConstants.AUDIT_BLOCKED.equals(auditStatus);
    }

    public boolean needReview() {
        return CoreConstants.AUDIT_REVIEW.equals(auditStatus);
    }

    /**
     * 映射到帖子 {@code status}：拦截→blocked，待审→pending，其余→published。
     */
    public String postStatus() {
        if (blocked()) {
            return CoreConstants.POST_STATUS_BLOCKED;
        }
        if (needReview()) {
            return CoreConstants.POST_STATUS_PENDING;
        }
        return CoreConstants.POST_STATUS_PUBLISHED;
    }
}
