package yunyu.jxforum.core.content.service;

/**
 * 本地 UGC 过滤引擎（core-service 设计文档 3.3）。
 * <p>被帖子/评论/评价发布链路调用，规则常驻内存，命中即停。
 */
public interface FilterEngine {

    /**
     * 检测文本。
     *
     * @param text  待检测内容（null/空白直接 pass）
     * @param scope 适用范围：post / comment（规则 scope=all 时全场景生效）
     */
    FilterResult check(String text, String scope);

    /** 规则变更后立即失效内存缓存。 */
    void refresh();
}
