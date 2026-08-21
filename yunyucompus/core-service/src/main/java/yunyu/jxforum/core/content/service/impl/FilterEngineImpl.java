package yunyu.jxforum.core.content.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.core.content.entity.ContentFilterRule;
import yunyu.jxforum.core.content.mapper.ContentFilterRuleMapper;
import yunyu.jxforum.core.content.service.FilterEngine;
import yunyu.jxforum.core.content.service.FilterResult;
import yunyu.jxforum.core.support.constant.CoreConstants;

/**
 * 本地过滤引擎实现。
 * <p>规则表变更极低频、检测调用极高频，因此规则装进内存并按 {@code enabled + sort_order} 预排序，
 * 缓存 60 秒自动过期（后台改规则会主动 refresh，60 秒只是多实例部署时的兜底收敛）。
 * <p>正则在装载时一次性编译，避免每次检测重复编译；非法正则直接跳过并告警，不影响其他规则。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FilterEngineImpl implements FilterEngine {

    private final ContentFilterRuleMapper contentFilterRuleMapper;

    /** 已编译规则快照，整体替换保证读线程无锁可见。 */
    private volatile List<CompiledRule> rules = List.of();
    private final AtomicLong loadedAt = new AtomicLong(0L);

    @Override
    public FilterResult check(String text, String scope) {
        if (!StringUtils.hasText(text)) {
            return FilterResult.pass(text);
        }
        for (CompiledRule rule : currentRules()) {
            if (!rule.matchScope(scope)) {
                continue;
            }
            if (!rule.matches(text)) {
                continue;
            }
            increaseHitCount(rule.id());
            // 设计文档 3.3：命中即停，返回第一条命中规则的动作
            if (CoreConstants.FILTER_ACTION_REPLACE.equals(rule.action())) {
                String mask = StringUtils.hasText(rule.maskText()) ? rule.maskText() : "***";
                return new FilterResult(CoreConstants.FILTER_ACTION_REPLACE,
                        rule.replace(text, mask), rule.id(), rule.name());
            }
            return new FilterResult(rule.action(), text, rule.id(), rule.name());
        }
        return FilterResult.pass(text);
    }

    @Override
    public void refresh() {
        loadedAt.set(0L);
        currentRules();
    }

    private List<CompiledRule> currentRules() {
        long now = System.currentTimeMillis();
        long last = loadedAt.get();
        if (now - last < CoreConstants.TTL_FILTER_RULE_SECONDS * 1000L && last > 0L) {
            return rules;
        }
        synchronized (this) {
            if (now - loadedAt.get() < CoreConstants.TTL_FILTER_RULE_SECONDS * 1000L && loadedAt.get() > 0L) {
                return rules;
            }
            rules = load();
            loadedAt.set(System.currentTimeMillis());
            return rules;
        }
    }

    private List<CompiledRule> load() {
        List<ContentFilterRule> rows;
        try {
            rows = contentFilterRuleMapper.selectList(Wrappers.<ContentFilterRule>lambdaQuery()
                    .eq(ContentFilterRule::getEnabled, 1)
                    .orderByAsc(ContentFilterRule::getSortOrder)
                    .orderByAsc(ContentFilterRule::getId));
        } catch (Exception e) {
            // 规则表读不到不能让发帖整体不可用，退化为「无本地规则」
            log.warn("[FILTER] 规则加载失败，本次沿用空规则集 cause={}", e.getMessage());
            return List.of();
        }
        List<CompiledRule> compiled = new ArrayList<>(rows.size());
        for (ContentFilterRule row : rows) {
            if (!StringUtils.hasText(row.getPattern())) {
                continue;
            }
            String type = StringUtils.hasText(row.getRuleType())
                    ? row.getRuleType().toLowerCase(Locale.ROOT) : CoreConstants.FILTER_TYPE_KEYWORD;
            Pattern regex = null;
            if (CoreConstants.FILTER_TYPE_REGEX.equals(type)) {
                try {
                    regex = Pattern.compile(row.getPattern());
                } catch (PatternSyntaxException e) {
                    log.warn("[FILTER] 规则正则非法已跳过 id={} name={} pattern={}",
                            row.getId(), row.getName(), row.getPattern());
                    continue;
                }
            }
            compiled.add(new CompiledRule(row.getId(), row.getName(), type, row.getPattern(), regex,
                    StringUtils.hasText(row.getAction()) ? row.getAction() : CoreConstants.FILTER_ACTION_BLOCK,
                    row.getMaskText(),
                    StringUtils.hasText(row.getScope()) ? row.getScope() : CoreConstants.FILTER_SCOPE_ALL));
        }
        log.info("[FILTER] 规则装载完成 count={}", compiled.size());
        return List.copyOf(compiled);
    }

    /** 命中计数为统计用途，失败不影响主流程。 */
    private void increaseHitCount(Long ruleId) {
        try {
            // 原子自增，避免「读-改-写」丢更新；这是本项目唯一允许的 SQL 片段场景（计数器）
            contentFilterRuleMapper.update(null, Wrappers.<ContentFilterRule>lambdaUpdate()
                    .eq(ContentFilterRule::getId, ruleId)
                    .setSql("hit_count = hit_count + 1"));
        } catch (Exception e) {
            log.debug("[FILTER] 命中计数失败 ruleId={} cause={}", ruleId, e.getMessage());
        }
    }

    /**
     * 装载期已编译好的规则。
     */
    private record CompiledRule(Long id, String name, String ruleType, String pattern, Pattern regex,
                                String action, String maskText, String scope) {

        boolean matchScope(String target) {
            return CoreConstants.FILTER_SCOPE_ALL.equals(scope) || scope.equals(target);
        }

        boolean matches(String text) {
            return switch (ruleType) {
                case CoreConstants.FILTER_TYPE_REGEX -> regex != null && regex.matcher(text).find();
                case CoreConstants.FILTER_TYPE_PREFIX -> text.stripLeading().startsWith(pattern);
                default -> text.contains(pattern);
            };
        }

        String replace(String text, String mask) {
            if (CoreConstants.FILTER_TYPE_REGEX.equals(ruleType) && regex != null) {
                return regex.matcher(text).replaceAll(java.util.regex.Matcher.quoteReplacement(mask));
            }
            return text.replace(pattern, mask);
        }
    }
}
