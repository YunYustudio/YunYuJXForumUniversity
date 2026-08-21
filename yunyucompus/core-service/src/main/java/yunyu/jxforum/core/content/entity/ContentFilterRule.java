package yunyu.jxforum.core.content.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 内容过滤规则（数据库设计文档 4.15）。
 * <p>规则由管理后台维护，引擎按 {@code enabled + sort_order} 装载进内存，命中即停。
 */
@Data
@TableName("yunyu_compus_core_content_filter_rule")
public class ContentFilterRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 规则名称（中文命名，便于后台识别）。 */
    private String name;

    /** keyword / prefix / regex。 */
    private String ruleType;

    /** 匹配模式，按 ruleType 解释。 */
    private String pattern;

    /** block / replace / review。 */
    private String action;

    /** action=replace 时的替换文本。 */
    private String maskText;

    /** all / post / comment。 */
    private String scope;

    private Integer enabled;

    /** 命中次数统计。 */
    private Integer hitCount;

    /** 优先级，越小越先匹配。 */
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
