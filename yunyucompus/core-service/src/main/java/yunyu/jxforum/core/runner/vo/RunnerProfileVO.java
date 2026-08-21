package yunyu.jxforum.core.runner.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.runner.entity.RunnerProfile;

/**
 * 跑腿员档案视图（不暴露身份证 HMAC 等敏感字段，仅展示脱敏后4位 + 实名状态）。
 */
@Data
@Schema(description = "跑腿员档案")
public class RunnerProfileVO {

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "校园认证状态：none/submitted/approved/rejected/deactivated")
    private String certifyStatus;

    @Schema(description = "学校ID")
    private Long schoolId;

    @Schema(description = "校区ID")
    private Long campusId;

    @Schema(description = "学号")
    private String studentId;

    @Schema(description = "实名状态：none/submitted/approved/rejected")
    private String realnameStatus;

    @Schema(description = "实名姓名（核验通过后展示）")
    private String identityName;

    @Schema(description = "身份证后4位（脱敏）")
    private String identityIdLast4;

    @Schema(description = "累计接单")
    private Integer totalOrders;

    @Schema(description = "累计完成")
    private Integer totalCompleted;

    @Schema(description = "累计取消")
    private Integer totalCancelled;

    @Schema(description = "驳回原因")
    private String rejectReason;

    @Schema(description = "认证通过时间")
    private Long certifiedAt;

    @Schema(description = "创建时间")
    private Long createdAt;

    @Schema(description = "更新时间")
    private Long updatedAt;

    public static RunnerProfileVO of(RunnerProfile p) {
        RunnerProfileVO vo = new RunnerProfileVO();
        vo.setUserId(p.getUserId());
        vo.setCertifyStatus(p.getCertifyStatus());
        vo.setSchoolId(p.getSchoolId());
        vo.setCampusId(p.getCampusId());
        vo.setStudentId(p.getStudentId());
        vo.setRealnameStatus(p.getRealnameStatus());
        vo.setIdentityName(p.getIdentityName());
        vo.setIdentityIdLast4(p.getIdentityIdLast4());
        vo.setTotalOrders(p.getTotalOrders());
        vo.setTotalCompleted(p.getTotalCompleted());
        vo.setTotalCancelled(p.getTotalCancelled());
        vo.setRejectReason(p.getRejectReason());
        vo.setCertifiedAt(p.getCertifiedAt());
        vo.setCreatedAt(p.getCreatedAt());
        vo.setUpdatedAt(p.getUpdatedAt());
        return vo;
    }

    /** 无档案时的默认视图（certify_status=none, realname_status=none）。 */
    public static RunnerProfileVO none(Long userId) {
        RunnerProfileVO vo = new RunnerProfileVO();
        vo.setUserId(userId);
        vo.setCertifyStatus("none");
        vo.setRealnameStatus("none");
        vo.setTotalOrders(0);
        vo.setTotalCompleted(0);
        vo.setTotalCancelled(0);
        return vo;
    }
}
