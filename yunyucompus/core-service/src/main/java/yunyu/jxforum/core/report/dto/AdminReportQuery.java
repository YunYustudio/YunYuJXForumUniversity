package yunyu.jxforum.core.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 后台举报检索入参。
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "后台举报检索入参")
public class AdminReportQuery extends PageQuery {

    @Schema(description = "状态：pending / processing / resolved / rejected")
    private String status;

    @Schema(description = "举报对象类型：post / comment")
    private String targetType;

    @Schema(description = "举报对象ID")
    private Long targetId;

    @Schema(description = "举报人用户ID")
    private Long reporterId;

    @Schema(description = "举报原因编码")
    private String reason;
}
