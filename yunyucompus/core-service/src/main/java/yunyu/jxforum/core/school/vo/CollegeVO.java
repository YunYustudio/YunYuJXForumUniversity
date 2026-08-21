package yunyu.jxforum.core.school.vo;

import java.util.ArrayList;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.school.entity.College;

/**
 * 院系节点（学校树第三层），children 为专业。
 */
@Data
@Schema(description = "院系")
public class CollegeVO {

    @Schema(description = "院系ID")
    private Long id;

    @Schema(description = "所属学校ID")
    private Long schoolId;

    @Schema(description = "院系名称")
    private String name;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "专业列表")
    private List<MajorVO> majors = new ArrayList<>();

    public static CollegeVO of(College college) {
        CollegeVO vo = new CollegeVO();
        vo.setId(college.getId());
        vo.setSchoolId(college.getSchoolId());
        vo.setName(college.getName());
        vo.setSort(college.getSort());
        return vo;
    }
}
