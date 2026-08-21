package yunyu.jxforum.core.content.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.content.entity.ContentFilterRule;

/**
 * 过滤规则（后台列表行）。
 */
@Data
@Schema(description = "内容过滤规则")
public class FilterRuleVO {

    @Schema(description = "规则ID")
    private Long id;

    @Schema(description = "规则名称")
    private String name;

    @Schema(description = "规则类型")
    private String ruleType;

    @Schema(description = "匹配模式")
    private String pattern;

    @Schema(description = "处理动作")
    private String action;

    @Schema(description = "替换文本")
    private String maskText;

    @Schema(description = "应用范围")
    private String scope;

    @Schema(description = "是否启用")
    private Integer enabled;

    @Schema(description = "命中次数")
    private Integer hitCount;

    @Schema(description = "优先级")
    private Integer sortOrder;

    @Schema(description = "创建时间（毫秒时间戳）")
    private Long createdAt;

    @Schema(description = "更新时间（毫秒时间戳）")
    private Long updatedAt;

    public static FilterRuleVO of(ContentFilterRule rule) {
        FilterRuleVO vo = new FilterRuleVO();
        vo.setId(rule.getId());
        vo.setName(rule.getName());
        vo.setRuleType(rule.getRuleType());
        vo.setPattern(rule.getPattern());
        vo.setAction(rule.getAction());
        vo.setMaskText(rule.getMaskText());
        vo.setScope(rule.getScope());
        vo.setEnabled(rule.getEnabled());
        vo.setHitCount(rule.getHitCount());
        vo.setSortOrder(rule.getSortOrder());
        vo.setCreatedAt(rule.getCreatedAt());
        vo.setUpdatedAt(rule.getUpdatedAt());
        return vo;
    }
}
