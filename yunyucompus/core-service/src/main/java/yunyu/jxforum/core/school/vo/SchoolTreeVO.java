package yunyu.jxforum.core.school.vo;

import java.util.ArrayList;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.school.entity.School;

/**
 * 学校节点（学校树第一层）：校区列表 + 院系（含专业）列表。
 * <p>院系挂在学校下而不是校区下，与建表脚本一致（college.school_id）。
 */
@Data
@Schema(description = "学校（含校区/院系/专业四层树）")
public class SchoolTreeVO {

    @Schema(description = "学校ID")
    private Long id;

    @Schema(description = "学校名称")
    private String name;

    @Schema(description = "学校编码")
    private String code;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "是否启用：1 启用 0 停用")
    private Integer enabled;

    @Schema(description = "校区列表")
    private List<CampusVO> campuses = new ArrayList<>();

    @Schema(description = "院系列表（含专业）")
    private List<CollegeVO> colleges = new ArrayList<>();

    public static SchoolTreeVO of(School school) {
        SchoolTreeVO vo = new SchoolTreeVO();
        vo.setId(school.getId());
        vo.setName(school.getName());
        vo.setCode(school.getCode());
        vo.setSort(school.getSort());
        vo.setEnabled(school.getEnabled());
        return vo;
    }
}
