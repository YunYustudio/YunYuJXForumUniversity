package yunyu.jxforum.core.content.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 过滤规则列表查询（后台）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "过滤规则查询")
public class FilterRuleQuery extends PageQuery {

    @Schema(description = "关键字（规则名/匹配模式模糊）")
    private String keyword;

    @Schema(description = "应用范围：all/post/comment")
    private String scope;

    @Schema(description = "是否启用：1/0")
    private Integer enabled;
}
