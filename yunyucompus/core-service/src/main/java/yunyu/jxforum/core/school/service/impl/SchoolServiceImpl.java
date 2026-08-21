package yunyu.jxforum.core.school.service.impl;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.school.dto.CampusSaveRequest;
import yunyu.jxforum.core.school.dto.CollegeSaveRequest;
import yunyu.jxforum.core.school.dto.MajorSaveRequest;
import yunyu.jxforum.core.school.dto.SchoolSaveRequest;
import yunyu.jxforum.core.school.entity.Campus;
import yunyu.jxforum.core.school.entity.College;
import yunyu.jxforum.core.school.entity.Major;
import yunyu.jxforum.core.school.entity.School;
import yunyu.jxforum.core.school.mapper.CampusMapper;
import yunyu.jxforum.core.school.mapper.CollegeMapper;
import yunyu.jxforum.core.school.mapper.MajorMapper;
import yunyu.jxforum.core.school.mapper.SchoolMapper;
import yunyu.jxforum.core.school.service.SchoolService;
import yunyu.jxforum.core.school.vo.CampusVO;
import yunyu.jxforum.core.school.vo.CollegeVO;
import yunyu.jxforum.core.school.vo.MajorVO;
import yunyu.jxforum.core.school.vo.SchoolTreeVO;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.support.event.DomainEventPublisher;

/**
 * 学校校区服务实现。
 * <p>读：整树一次性装配（4 条全表查询 + 内存挂树），命中 Redis 时零查库；
 * 写：后台低频操作，每次写完直接删缓存 key，并广播 {@code config.changed} 让其他节点/digital 感知。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SchoolServiceImpl implements SchoolService {

    private static final int ENABLED = 1;

    private final SchoolMapper schoolMapper;
    private final CampusMapper campusMapper;
    private final CollegeMapper collegeMapper;
    private final MajorMapper majorMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final DomainEventPublisher eventPublisher;

    /* ================= 用户端读 ================= */

    @Override
    public List<SchoolTreeVO> tree() {
        List<SchoolTreeVO> cached = readCache();
        if (cached != null) {
            return cached;
        }
        List<SchoolTreeVO> tree = buildTree(true);
        writeCache(tree);
        return tree;
    }

    @Override
    public List<CampusVO> campusesOf(Long schoolId) {
        if (schoolId == null) {
            return List.of();
        }
        return tree().stream()
                .filter(s -> schoolId.equals(s.getId()))
                .findFirst()
                .map(SchoolTreeVO::getCampuses)
                .orElseGet(List::of);
    }

    @Override
    public List<CollegeVO> collegesOf(Long schoolId) {
        if (schoolId == null) {
            return List.of();
        }
        return tree().stream()
                .filter(s -> schoolId.equals(s.getId()))
                .findFirst()
                .map(SchoolTreeVO::getColleges)
                .orElseGet(List::of);
    }

    @Override
    public Campus requireEnabledCampus(Long campusId) {
        Campus campus = campusId == null ? null : campusMapper.selectById(campusId);
        if (campus == null || !Objects.equals(ENABLED, campus.getEnabled())) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "校区不存在或已停用");
        }
        return campus;
    }

    /* ================= 后台维护 ================= */

    @Override
    public List<SchoolTreeVO> adminTree() {
        return buildTree(false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createSchool(SchoolSaveRequest request) {
        ensureSchoolNameFree(request.getName(), null);
        ensureSchoolCodeFree(request.getCode(), null);
        School school = new School();
        school.setName(request.getName().trim());
        school.setCode(StringUtils.hasText(request.getCode()) ? request.getCode().trim() : null);
        school.setSort(request.getSort() == null ? 0 : request.getSort());
        school.setEnabled(request.getEnabled() == null ? ENABLED : request.getEnabled());
        schoolMapper.insert(school);
        evictTree("school.create", school.getId());
        return school.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSchool(Long id, SchoolSaveRequest request) {
        School exists = requireSchool(id);
        ensureSchoolNameFree(request.getName(), id);
        ensureSchoolCodeFree(request.getCode(), id);
        School update = new School();
        update.setId(exists.getId());
        update.setName(request.getName().trim());
        update.setCode(StringUtils.hasText(request.getCode()) ? request.getCode().trim() : null);
        if (request.getSort() != null) {
            update.setSort(request.getSort());
        }
        if (request.getEnabled() != null) {
            update.setEnabled(request.getEnabled());
        }
        schoolMapper.updateById(update);
        evictTree("school.update", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSchool(Long id) {
        requireSchool(id);
        long campusCount = campusMapper.selectCount(
                Wrappers.<Campus>lambdaQuery().eq(Campus::getSchoolId, id));
        long collegeCount = collegeMapper.selectCount(
                Wrappers.<College>lambdaQuery().eq(College::getSchoolId, id));
        if (campusCount > 0 || collegeCount > 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "该学校下仍有校区或院系，请先删除子节点");
        }
        schoolMapper.deleteById(id);
        evictTree("school.delete", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCampus(CampusSaveRequest request) {
        requireSchool(request.getSchoolId());
        ensureCampusNameFree(request.getSchoolId(), request.getName(), null);
        Campus campus = new Campus();
        applyCampus(campus, request);
        campus.setEnabled(request.getEnabled() == null ? ENABLED : request.getEnabled());
        campusMapper.insert(campus);
        evictTree("campus.create", campus.getId());
        return campus.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCampus(Long id, CampusSaveRequest request) {
        Campus exists = campusMapper.selectById(id);
        if (exists == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "校区不存在");
        }
        requireSchool(request.getSchoolId());
        ensureCampusNameFree(request.getSchoolId(), request.getName(), id);
        Campus update = new Campus();
        update.setId(id);
        applyCampus(update, request);
        if (request.getEnabled() != null) {
            update.setEnabled(request.getEnabled());
        }
        campusMapper.updateById(update);
        evictTree("campus.update", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCampus(Long id) {
        if (campusMapper.selectById(id) == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "校区不存在");
        }
        campusMapper.deleteById(id);
        evictTree("campus.delete", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createCollege(CollegeSaveRequest request) {
        requireSchool(request.getSchoolId());
        ensureCollegeNameFree(request.getSchoolId(), request.getName(), null);
        College college = new College();
        college.setSchoolId(request.getSchoolId());
        college.setName(request.getName().trim());
        college.setSort(request.getSort() == null ? 0 : request.getSort());
        collegeMapper.insert(college);
        evictTree("college.create", college.getId());
        return college.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateCollege(Long id, CollegeSaveRequest request) {
        if (collegeMapper.selectById(id) == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "院系不存在");
        }
        requireSchool(request.getSchoolId());
        ensureCollegeNameFree(request.getSchoolId(), request.getName(), id);
        College update = new College();
        update.setId(id);
        update.setSchoolId(request.getSchoolId());
        update.setName(request.getName().trim());
        if (request.getSort() != null) {
            update.setSort(request.getSort());
        }
        collegeMapper.updateById(update);
        evictTree("college.update", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteCollege(Long id) {
        if (collegeMapper.selectById(id) == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "院系不存在");
        }
        long majorCount = majorMapper.selectCount(
                Wrappers.<Major>lambdaQuery().eq(Major::getCollegeId, id));
        if (majorCount > 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "该院系下仍有专业，请先删除专业");
        }
        collegeMapper.deleteById(id);
        evictTree("college.delete", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createMajor(MajorSaveRequest request) {
        requireCollege(request.getCollegeId());
        ensureMajorNameFree(request.getCollegeId(), request.getName(), null);
        Major major = new Major();
        major.setCollegeId(request.getCollegeId());
        major.setName(request.getName().trim());
        major.setSort(request.getSort() == null ? 0 : request.getSort());
        majorMapper.insert(major);
        evictTree("major.create", major.getId());
        return major.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMajor(Long id, MajorSaveRequest request) {
        if (majorMapper.selectById(id) == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "专业不存在");
        }
        requireCollege(request.getCollegeId());
        ensureMajorNameFree(request.getCollegeId(), request.getName(), id);
        Major update = new Major();
        update.setId(id);
        update.setCollegeId(request.getCollegeId());
        update.setName(request.getName().trim());
        if (request.getSort() != null) {
            update.setSort(request.getSort());
        }
        majorMapper.updateById(update);
        evictTree("major.update", id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMajor(Long id) {
        if (majorMapper.selectById(id) == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "专业不存在");
        }
        majorMapper.deleteById(id);
        evictTree("major.delete", id);
    }

    /* ================= 内部方法 ================= */

    /**
     * 装配整树。
     *
     * @param onlyEnabled true=仅启用节点（用户端），false=全部（后台）
     */
    private List<SchoolTreeVO> buildTree(boolean onlyEnabled) {
        List<School> schools = schoolMapper.selectList(Wrappers.<School>lambdaQuery()
                .eq(onlyEnabled, School::getEnabled, ENABLED)
                .orderByAsc(School::getSort)
                .orderByAsc(School::getId));
        if (schools.isEmpty()) {
            return List.of();
        }
        List<Campus> campuses = campusMapper.selectList(Wrappers.<Campus>lambdaQuery()
                .eq(onlyEnabled, Campus::getEnabled, ENABLED)
                .orderByAsc(Campus::getSort)
                .orderByAsc(Campus::getId));
        List<College> colleges = collegeMapper.selectList(Wrappers.<College>lambdaQuery()
                .orderByAsc(College::getSort)
                .orderByAsc(College::getId));
        List<Major> majors = majorMapper.selectList(Wrappers.<Major>lambdaQuery()
                .orderByAsc(Major::getSort)
                .orderByAsc(Major::getId));

        Map<Long, List<MajorVO>> majorsByCollege = majors.stream()
                .collect(Collectors.groupingBy(Major::getCollegeId,
                        LinkedHashMap::new,
                        Collectors.mapping(MajorVO::of, Collectors.toList())));

        Map<Long, List<CampusVO>> campusesBySchool = campuses.stream()
                .collect(Collectors.groupingBy(Campus::getSchoolId,
                        LinkedHashMap::new,
                        Collectors.mapping(CampusVO::of, Collectors.toList())));

        Map<Long, List<CollegeVO>> collegesBySchool = new LinkedHashMap<>();
        for (College college : colleges) {
            CollegeVO vo = CollegeVO.of(college);
            vo.setMajors(majorsByCollege.getOrDefault(college.getId(), new ArrayList<>()));
            collegesBySchool.computeIfAbsent(college.getSchoolId(), k -> new ArrayList<>()).add(vo);
        }

        List<SchoolTreeVO> tree = new ArrayList<>(schools.size());
        for (School school : schools) {
            SchoolTreeVO vo = SchoolTreeVO.of(school);
            vo.setCampuses(campusesBySchool.getOrDefault(school.getId(), new ArrayList<>()));
            vo.setColleges(collegesBySchool.getOrDefault(school.getId(), new ArrayList<>()));
            tree.add(vo);
        }
        tree.sort(Comparator.comparing(
                (SchoolTreeVO s) -> s.getSort() == null ? 0 : s.getSort()).thenComparing(SchoolTreeVO::getId));
        return tree;
    }

    private List<SchoolTreeVO> readCache() {
        try {
            String raw = stringRedisTemplate.opsForValue().get(CommonConstants.CACHE_SCHOOL_TREE);
            if (!StringUtils.hasText(raw)) {
                return null;
            }
            return objectMapper.readValue(raw, new TypeReference<List<SchoolTreeVO>>() {
            });
        } catch (Exception e) {
            log.warn("[SCHOOL-TREE] 读缓存失败，回退查库 cause={}", e.getMessage());
            return null;
        }
    }

    private void writeCache(List<SchoolTreeVO> tree) {
        try {
            stringRedisTemplate.opsForValue().set(CommonConstants.CACHE_SCHOOL_TREE,
                    objectMapper.writeValueAsString(tree),
                    Duration.ofSeconds(CoreConstants.TTL_SCHOOL_TREE_SECONDS));
        } catch (Exception e) {
            log.warn("[SCHOOL-TREE] 写缓存失败（不影响返回）cause={}", e.getMessage());
        }
    }

    /** 失效整树缓存并广播，让其他实例与 digital 侧同步刷新。 */
    private void evictTree(String action, Long id) {
        try {
            stringRedisTemplate.delete(CommonConstants.CACHE_SCHOOL_TREE);
        } catch (Exception e) {
            log.warn("[SCHOOL-TREE] 失效缓存失败 action={} id={} cause={}", action, id, e.getMessage());
        }
        eventPublisher.publish(CommonConstants.EVENT_CONFIG_CHANGED,
                DomainEventPublisher.payload("scope", "school.tree", "action", action, "id", id));
        log.info("[SCHOOL-TREE] 基础数据变更 action={} id={}", action, id);
    }

    private School requireSchool(Long schoolId) {
        School school = schoolId == null ? null : schoolMapper.selectById(schoolId);
        if (school == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "学校不存在");
        }
        return school;
    }

    private void requireCollege(Long collegeId) {
        if (collegeId == null || collegeMapper.selectById(collegeId) == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "院系不存在");
        }
    }

    private void ensureSchoolNameFree(String name, Long excludeId) {
        long count = schoolMapper.selectCount(Wrappers.<School>lambdaQuery()
                .eq(School::getName, name.trim())
                .ne(excludeId != null, School::getId, excludeId));
        if (count > 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "学校名称已存在");
        }
    }

    private void ensureSchoolCodeFree(String code, Long excludeId) {
        if (!StringUtils.hasText(code)) {
            return;
        }
        long count = schoolMapper.selectCount(Wrappers.<School>lambdaQuery()
                .eq(School::getCode, code.trim())
                .ne(excludeId != null, School::getId, excludeId));
        if (count > 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "学校编码已存在");
        }
    }

    private void ensureCampusNameFree(Long schoolId, String name, Long excludeId) {
        long count = campusMapper.selectCount(Wrappers.<Campus>lambdaQuery()
                .eq(Campus::getSchoolId, schoolId)
                .eq(Campus::getName, name.trim())
                .ne(excludeId != null, Campus::getId, excludeId));
        if (count > 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "该学校下已有同名校区");
        }
    }

    private void ensureCollegeNameFree(Long schoolId, String name, Long excludeId) {
        long count = collegeMapper.selectCount(Wrappers.<College>lambdaQuery()
                .eq(College::getSchoolId, schoolId)
                .eq(College::getName, name.trim())
                .ne(excludeId != null, College::getId, excludeId));
        if (count > 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "该学校下已有同名院系");
        }
    }

    private void ensureMajorNameFree(Long collegeId, String name, Long excludeId) {
        long count = majorMapper.selectCount(Wrappers.<Major>lambdaQuery()
                .eq(Major::getCollegeId, collegeId)
                .eq(Major::getName, name.trim())
                .ne(excludeId != null, Major::getId, excludeId));
        if (count > 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "该院系下已有同名专业");
        }
    }

    private void applyCampus(Campus campus, CampusSaveRequest request) {
        campus.setSchoolId(request.getSchoolId());
        campus.setName(request.getName().trim());
        campus.setLocation(request.getLocation());
        campus.setLatitude(request.getLatitude());
        campus.setLongitude(request.getLongitude());
        campus.setRunnerServiceQr(request.getRunnerServiceQr());
        if (request.getSort() != null) {
            campus.setSort(request.getSort());
        }
    }
}
