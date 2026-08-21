package yunyu.jxforum.core.school.service;

import java.util.List;

import yunyu.jxforum.core.school.dto.CampusSaveRequest;
import yunyu.jxforum.core.school.dto.CollegeSaveRequest;
import yunyu.jxforum.core.school.dto.MajorSaveRequest;
import yunyu.jxforum.core.school.dto.SchoolSaveRequest;
import yunyu.jxforum.core.school.entity.Campus;
import yunyu.jxforum.core.school.vo.CampusVO;
import yunyu.jxforum.core.school.vo.CollegeVO;
import yunyu.jxforum.core.school.vo.SchoolTreeVO;

/**
 * 学校校区域服务：树形基础数据的读取（用户端）与维护（后台）。
 * <p>树数据变更极低频，用户端整树走 Redis 缓存；后台任一写操作后失效缓存并广播 config.changed。
 */
public interface SchoolService {

    /* ---------- 用户端读 ---------- */

    /** 四层树（学校→校区/院系→专业），仅含启用中的学校与校区，Redis 缓存。 */
    List<SchoolTreeVO> tree();

    /** 某校的校区列表（级联选择器用，走整树缓存过滤，不额外查库）。 */
    List<CampusVO> campusesOf(Long schoolId);

    /** 某校的院系（含专业）列表。 */
    List<CollegeVO> collegesOf(Long schoolId);

    /** 校区必须存在且启用，否则抛业务异常；返回实体供调用方回填 schoolId。 */
    Campus requireEnabledCampus(Long campusId);

    /* ---------- 后台维护 ---------- */

    /** 后台整树（含停用节点）。 */
    List<SchoolTreeVO> adminTree();

    Long createSchool(SchoolSaveRequest request);

    void updateSchool(Long id, SchoolSaveRequest request);

    void deleteSchool(Long id);

    Long createCampus(CampusSaveRequest request);

    void updateCampus(Long id, CampusSaveRequest request);

    void deleteCampus(Long id);

    Long createCollege(CollegeSaveRequest request);

    void updateCollege(Long id, CollegeSaveRequest request);

    void deleteCollege(Long id);

    Long createMajor(MajorSaveRequest request);

    void updateMajor(Long id, MajorSaveRequest request);

    void deleteMajor(Long id);
}
