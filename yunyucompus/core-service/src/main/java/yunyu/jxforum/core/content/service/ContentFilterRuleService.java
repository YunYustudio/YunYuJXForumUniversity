package yunyu.jxforum.core.content.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.core.content.dto.FilterRuleQuery;
import yunyu.jxforum.core.content.dto.FilterRuleSaveRequest;
import yunyu.jxforum.core.content.vo.FilterRuleVO;

/**
 * 过滤规则管理（后台）。任一写操作后立即刷新 {@link FilterEngine} 内存缓存。
 */
public interface ContentFilterRuleService {

    PageResult<FilterRuleVO> page(FilterRuleQuery query);

    Long create(FilterRuleSaveRequest request);

    void update(Long id, FilterRuleSaveRequest request);

    void delete(Long id);

    /** 手动刷新规则缓存（多实例部署时逐台调用，或等 60 秒自动收敛）。 */
    void refresh();
}
