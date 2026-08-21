package yunyu.jxforum.core.content.service;

import yunyu.jxforum.core.support.constant.CoreConstants;

/**
 * 本地过滤引擎检测结果。
 *
 * @param action   pass / block / replace / review
 * @param text     处理后的文本（action=replace 时为替换后的内容，其余原样返回）
 * @param ruleId   命中规则 ID，未命中为 null
 * @param ruleName 命中规则名称，未命中为 null
 */
public record FilterResult(String action, String text, Long ruleId, String ruleName) {

    public static FilterResult pass(String text) {
        return new FilterResult(CoreConstants.FILTER_ACTION_PASS, text, null, null);
    }

    public boolean blocked() {
        return CoreConstants.FILTER_ACTION_BLOCK.equals(action);
    }

    public boolean needReview() {
        return CoreConstants.FILTER_ACTION_REVIEW.equals(action);
    }

    public boolean replaced() {
        return CoreConstants.FILTER_ACTION_REPLACE.equals(action);
    }

    /** 命中说明，写入 post/comment 的 audit_detail。 */
    public String detail() {
        if (ruleId == null) {
            return null;
        }
        return "{\"rule\":\"" + ruleName + "\",\"ruleId\":" + ruleId + ",\"action\":\"" + action + "\"}";
    }
}
