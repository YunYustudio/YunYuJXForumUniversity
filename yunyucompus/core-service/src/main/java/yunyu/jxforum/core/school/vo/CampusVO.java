package yunyu.jxforum.core.school.vo;

import java.math.BigDecimal;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.school.entity.Campus;

/**
 * 校区节点（学校树第二层）。
 */
@Data
@Schema(description = "校区")
public class CampusVO {

    @Schema(description = "校区ID")
    private Long id;

    @Schema(description = "所属学校ID")
    private Long schoolId;

    @Schema(description = "校区名称")
    private String name;

    @Schema(description = "地理位置")
    private String location;

    @Schema(description = "纬度(gcj02)")
    private BigDecimal latitude;

    @Schema(description = "经度(gcj02)")
    private BigDecimal longitude;

    @Schema(description = "跑腿客服二维码")
    private String runnerServiceQr;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "是否启用：1 启用 0 停用")
    private Integer enabled;

    public static CampusVO of(Campus campus) {
        CampusVO vo = new CampusVO();
        vo.setId(campus.getId());
        vo.setSchoolId(campus.getSchoolId());
        vo.setName(campus.getName());
        vo.setLocation(campus.getLocation());
        vo.setLatitude(campus.getLatitude());
        vo.setLongitude(campus.getLongitude());
        vo.setRunnerServiceQr(campus.getRunnerServiceQr());
        vo.setSort(campus.getSort());
        vo.setEnabled(campus.getEnabled());
        return vo;
    }
}
