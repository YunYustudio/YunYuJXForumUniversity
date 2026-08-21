package yunyu.jxforum.core.report.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.report.entity.Report;

/**
 * 我的举报（C 端）。
 * <p>不暴露 {@code handled_by}：举报人没必要知道是哪个管理员处理的。
 */
@Data
@Schema(description = "我的举报")
public class ReportVO {

    @Schema(description = "举报ID")
    private Long id;

    @Schema(description = "举报对象类型：post / comment")
    private String targetType;

    @Schema(description = "举报对象ID")
    private Long targetId;

    @Schema(description = "举报原因编码")
    private String reason;

    @Schema(description = "补充说明")
    private String description;

    @Schema(description = "状态：pending / processing / resolved / rejected")
    private String status;

    @Schema(description = "处理备注")
    private String handleNote;

    @Schema(description = "处理时间")
    private Long handledAt;

    @Schema(description = "提交时间")
    private Long createdAt;

    @Schema(description = "被举报内容摘要（帖子标题 / 评论内容）")
    private String targetSummary;

    @Schema(description = "被举报内容作者ID")
    private Long targetAuthorId;

    @Schema(description = "被举报内容作者昵称")
    private String targetAuthorName;

    @Schema(description = "被举报内容是否已下架")
    private Boolean targetRemoved;

    public static ReportVO of(Report report) {
        ReportVO vo = new ReportVO();
        vo.setId(report.getId());
        vo.setTargetType(report.getTargetType());
        vo.setTargetId(report.getTargetId());
        vo.setReason(report.getReason());
        vo.setDescription(report.getDescription());
        vo.setStatus(report.getStatus());
        vo.setHandleNote(report.getHandleNote());
        vo.setHandledAt(report.getHandledAt());
        vo.setCreatedAt(report.getCreatedAt());
        return vo;
    }
}
