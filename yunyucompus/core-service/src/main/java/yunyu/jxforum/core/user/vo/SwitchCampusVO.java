package yunyu.jxforum.core.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 切换校区结果。
 */
@Data
@Schema(description = "切换校区结果")
public class SwitchCampusVO {

    @Schema(description = "切换后的校区ID")
    private Long campusId;

    @Schema(description = "切换后的学校ID（按校区自动回填）")
    private Long schoolId;

    @Schema(description = "免费切换是否已用完（1 已用）")
    private Integer campusSwitchFreeUsed;

    @Schema(description = "本次是否消耗积分")
    private Boolean pointsCharged;

    @Schema(description = "本次消耗积分数")
    private Integer pointsCost;

    public static SwitchCampusVO of(Long campusId, Long schoolId, Integer freeUsed, boolean charged, int cost) {
        SwitchCampusVO vo = new SwitchCampusVO();
        vo.setCampusId(campusId);
        vo.setSchoolId(schoolId);
        vo.setCampusSwitchFreeUsed(freeUsed);
        vo.setPointsCharged(charged);
        vo.setPointsCost(charged ? cost : 0);
        return vo;
    }
}
