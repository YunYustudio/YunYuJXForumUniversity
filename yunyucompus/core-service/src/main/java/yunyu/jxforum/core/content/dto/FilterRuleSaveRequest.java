package yunyu.jxforum.core.content.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 过滤规则新增/修改入参（后台）。
 */
@Data
@Schema(description = "内容过滤规则保存入参")
public class FilterRuleSaveRequest {

    @Schema(description = "规则名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "规则名称不能为空")
    @Size(max = 100, message = "规则名称最长 100 字")
    private String name;

    @Schema(description = "规则类型：keyword/prefix/regex", defaultValue = "keyword")
    @Pattern(regexp = "keyword|prefix|regex", message = "规则类型只能是 keyword/prefix/regex")
    private String ruleType;

    @Schema(description = "匹配模式", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "匹配模式不能为空")
    @Size(max = 500, message = "匹配模式最长 500 字")
    private String pattern;

    @Schema(description = "处理动作：block/replace/review", defaultValue = "block")
    @Pattern(regexp = "block|replace|review", message = "处理动作只能是 block/replace/review")
    private String action;

    @Schema(description = "替换文本（action=replace 时生效）")
    @Size(max = 100, message = "替换文本最长 100 字")
    private String maskText;

    @Schema(description = "应用范围：all/post/comment", defaultValue = "all")
    @Pattern(regexp = "all|post|comment", message = "应用范围只能是 all/post/comment")
    private String scope;

    @Schema(description = "是否启用：1 启用 0 停用")
    private Integer enabled;

    @Schema(description = "优先级，越小越先匹配", defaultValue = "100")
    private Integer sortOrder;
}
