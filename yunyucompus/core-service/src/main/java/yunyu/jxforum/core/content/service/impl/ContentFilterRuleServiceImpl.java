package yunyu.jxforum.core.content.service.impl;

import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.content.dto.FilterRuleQuery;
import yunyu.jxforum.core.content.dto.FilterRuleSaveRequest;
import yunyu.jxforum.core.content.entity.ContentFilterRule;
import yunyu.jxforum.core.content.mapper.ContentFilterRuleMapper;
import yunyu.jxforum.core.content.service.ContentFilterRuleService;
import yunyu.jxforum.core.content.service.FilterEngine;
import yunyu.jxforum.core.content.vo.FilterRuleVO;
import yunyu.jxforum.core.support.constant.CoreConstants;

/**
 * 过滤规则管理实现。
 * <p>保存时对 regex 类型做一次编译校验，把「非法正则」挡在入库前，避免线上引擎装载时静默丢规则。
 */
@Service
@RequiredArgsConstructor
public class ContentFilterRuleServiceImpl implements ContentFilterRuleService {

    private final ContentFilterRuleMapper contentFilterRuleMapper;
    private final FilterEngine filterEngine;

    @Override
    public PageResult<FilterRuleVO> page(FilterRuleQuery query) {
        Page<ContentFilterRule> page = contentFilterRuleMapper.selectPage(
                Page.of(query.getPage(), query.getSize()),
                Wrappers.<ContentFilterRule>lambdaQuery()
                        .eq(query.getEnabled() != null, ContentFilterRule::getEnabled, query.getEnabled())
                        .eq(StringUtils.hasText(query.getScope()), ContentFilterRule::getScope, query.getScope())
                        .and(StringUtils.hasText(query.getKeyword()),
                                w -> w.like(ContentFilterRule::getName, query.getKeyword())
                                        .or().like(ContentFilterRule::getPattern, query.getKeyword()))
                        .orderByAsc(ContentFilterRule::getSortOrder)
                        .orderByDesc(ContentFilterRule::getId));
        List<FilterRuleVO> list = page.getRecords().stream().map(FilterRuleVO::of).toList();
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(FilterRuleSaveRequest request) {
        ContentFilterRule rule = new ContentFilterRule();
        apply(rule, request);
        rule.setHitCount(0);
        contentFilterRuleMapper.insert(rule);
        filterEngine.refresh();
        return rule.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, FilterRuleSaveRequest request) {
        if (contentFilterRuleMapper.selectById(id) == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "规则不存在");
        }
        ContentFilterRule rule = new ContentFilterRule();
        rule.setId(id);
        apply(rule, request);
        contentFilterRuleMapper.updateById(rule);
        filterEngine.refresh();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (contentFilterRuleMapper.selectById(id) == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "规则不存在");
        }
        contentFilterRuleMapper.deleteById(id);
        filterEngine.refresh();
    }

    @Override
    public void refresh() {
        filterEngine.refresh();
    }

    private void apply(ContentFilterRule rule, FilterRuleSaveRequest request) {
        String ruleType = StringUtils.hasText(request.getRuleType())
                ? request.getRuleType() : CoreConstants.FILTER_TYPE_KEYWORD;
        if (CoreConstants.FILTER_TYPE_REGEX.equals(ruleType)) {
            try {
                Pattern.compile(request.getPattern());
            } catch (PatternSyntaxException e) {
                throw new BizException(ResultCode.COMMON_PARAM_INVALID, "正则表达式非法：" + e.getDescription());
            }
        }
        String action = StringUtils.hasText(request.getAction())
                ? request.getAction() : CoreConstants.FILTER_ACTION_BLOCK;
        if (CoreConstants.FILTER_ACTION_REPLACE.equals(action) && !StringUtils.hasText(request.getMaskText())) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "替换动作必须填写替换文本");
        }
        rule.setName(request.getName().trim());
        rule.setRuleType(ruleType);
        rule.setPattern(request.getPattern());
        rule.setAction(action);
        rule.setMaskText(request.getMaskText());
        rule.setScope(StringUtils.hasText(request.getScope()) ? request.getScope() : CoreConstants.FILTER_SCOPE_ALL);
        rule.setEnabled(request.getEnabled() == null ? 1 : request.getEnabled());
        rule.setSortOrder(request.getSortOrder() == null ? 100 : request.getSortOrder());
    }
}
