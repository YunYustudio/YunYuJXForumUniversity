package yunyu.jxforum.core.report.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.report.entity.Report;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 后台举报视图。
 * <p>列表直接带上被举报内容摘要与作者，管理员不用再点进帖子/评论详情才能判断。
 */
@Data
@Schema(description = "后台举报")
public class AdminReportVO {

    @Schema(description = "举报ID")
    private Long id;

    @Schema(description = "举报人ID")
    private Long reporterId;

    @Schema(description = "举报人摘要")
    private UserBriefVO reporter;

    @Schema(description = "举报对象类型：post / comment")
    private String targetType;

    @Schema(description = "举报对象ID")
    private Long targetId;

    @Schema(description = "举报原因编码")
    private String reason;

    @Schema(description = "补充说明")
    private String description;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "处理人管理员ID")
    private Long handledBy;

    @Schema(description = "处理时间")
    private Long handledAt;

    @Schema(description = "处理备注")
    private String handleNote;

    @Schema(description = "提交时间")
    private Long createdAt;

    @Schema(description = "被举报内容摘要；内容已被删除时为 null")
    private String targetSummary;

    @Schema(description = "被举报内容作者ID；内容已被删除时为 null")
    private Long targetAuthorId;

    @Schema(description = "被举报内容是否已下架/删除")
    private Boolean targetRemoved = false;

    public static AdminReportVO of(Report report) {
        AdminReportVO vo = new AdminReportVO();
        vo.setId(report.getId());
        vo.setReporterId(report.getReporterId());
        vo.setTargetType(report.getTargetType());
        vo.setTargetId(report.getTargetId());
        vo.setReason(report.getReason());
        vo.setDescription(report.getDescription());
        vo.setStatus(report.getStatus());
        vo.setHandledBy(report.getHandledBy());
        vo.setHandledAt(report.getHandledAt());
        vo.setHandleNote(report.getHandleNote());
        vo.setCreatedAt(report.getCreatedAt());
        return vo;
    }
}
