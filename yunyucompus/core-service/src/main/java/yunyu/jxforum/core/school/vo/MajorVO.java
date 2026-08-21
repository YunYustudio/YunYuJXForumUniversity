package yunyu.jxforum.core.school.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.school.entity.Major;

/**
 * 专业节点（学校树第四层）。
 */
@Data
@Schema(description = "专业")
public class MajorVO {

    @Schema(description = "专业ID")
    private Long id;

    @Schema(description = "所属院系ID")
    private Long collegeId;

    @Schema(description = "专业名称")
    private String name;

    @Schema(description = "排序")
    private Integer sort;

    public static MajorVO of(Major major) {
        MajorVO vo = new MajorVO();
        vo.setId(major.getId());
        vo.setCollegeId(major.getCollegeId());
        vo.setName(major.getName());
        vo.setSort(major.getSort());
        return vo;
    }
}
