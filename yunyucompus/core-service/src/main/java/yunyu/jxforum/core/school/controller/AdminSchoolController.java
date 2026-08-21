package yunyu.jxforum.core.school.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.school.dto.CampusSaveRequest;
import yunyu.jxforum.core.school.dto.CollegeSaveRequest;
import yunyu.jxforum.core.school.dto.MajorSaveRequest;
import yunyu.jxforum.core.school.dto.SchoolSaveRequest;
import yunyu.jxforum.core.school.service.SchoolService;
import yunyu.jxforum.core.school.vo.SchoolTreeVO;
import yunyu.jxforum.core.support.auth.RequirePermission;

/**
 * 学校校区维护（管理后台）。
 * <p>网关映射：{@code /adminapi/schools/**} → {@code /api/admin/schools/**}；
 * 由 {@code AdminAuthInterceptor} 统一校验管理员身份 / 内部 token。
 * <p>删除为软删（deleted_at），且要求先清空子节点，避免出现孤儿数据。
 */
@Tag(name = "A02-学校校区维护", description = "后台维护学校/校区/院系/专业")
@RestController
@RequestMapping("/api/admin/schools")
@RequiredArgsConstructor
public class AdminSchoolController {

    private final SchoolService schoolService;

    @Operation(summary = "后台整树", description = "含停用节点")
    @RequirePermission("config:view")
    @GetMapping("/tree")
    public R<List<SchoolTreeVO>> tree() {
        return R.ok(schoolService.adminTree());
    }

    /* ---------- 学校 ---------- */

    @Operation(summary = "新增学校")
    @RequirePermission("config:edit")
    @PostMapping
    public R<Long> createSchool(@Valid @RequestBody SchoolSaveRequest request) {
        return R.ok(schoolService.createSchool(request));
    }

    @Operation(summary = "修改学校")
    @RequirePermission("config:edit")
    @PutMapping("/{id}")
    public R<Void> updateSchool(@PathVariable Long id, @Valid @RequestBody SchoolSaveRequest request) {
        schoolService.updateSchool(id, request);
        return R.ok();
    }

    @Operation(summary = "删除学校", description = "存在校区或院系时拒绝")
    @RequirePermission("config:edit")
    @DeleteMapping("/{id}")
    public R<Void> deleteSchool(@PathVariable Long id) {
        schoolService.deleteSchool(id);
        return R.ok();
    }

    /* ---------- 校区 ---------- */

    @Operation(summary = "新增校区")
    @RequirePermission("config:edit")
    @PostMapping("/campuses")
    public R<Long> createCampus(@Valid @RequestBody CampusSaveRequest request) {
        return R.ok(schoolService.createCampus(request));
    }

    @Operation(summary = "修改校区")
    @RequirePermission("config:edit")
    @PutMapping("/campuses/{id}")
    public R<Void> updateCampus(@PathVariable Long id, @Valid @RequestBody CampusSaveRequest request) {
        schoolService.updateCampus(id, request);
        return R.ok();
    }

    @Operation(summary = "删除校区")
    @RequirePermission("config:edit")
    @DeleteMapping("/campuses/{id}")
    public R<Void> deleteCampus(@PathVariable Long id) {
        schoolService.deleteCampus(id);
        return R.ok();
    }

    /* ---------- 院系 ---------- */

    @Operation(summary = "新增院系")
    @RequirePermission("config:edit")
    @PostMapping("/colleges")
    public R<Long> createCollege(@Valid @RequestBody CollegeSaveRequest request) {
        return R.ok(schoolService.createCollege(request));
    }

    @Operation(summary = "修改院系")
    @RequirePermission("config:edit")
    @PutMapping("/colleges/{id}")
    public R<Void> updateCollege(@PathVariable Long id, @Valid @RequestBody CollegeSaveRequest request) {
        schoolService.updateCollege(id, request);
        return R.ok();
    }

    @Operation(summary = "删除院系", description = "存在专业时拒绝")
    @RequirePermission("config:edit")
    @DeleteMapping("/colleges/{id}")
    public R<Void> deleteCollege(@PathVariable Long id) {
        schoolService.deleteCollege(id);
        return R.ok();
    }

    /* ---------- 专业 ---------- */

    @Operation(summary = "新增专业")
    @RequirePermission("config:edit")
    @PostMapping("/majors")
    public R<Long> createMajor(@Valid @RequestBody MajorSaveRequest request) {
        return R.ok(schoolService.createMajor(request));
    }

    @Operation(summary = "修改专业")
    @RequirePermission("config:edit")
    @PutMapping("/majors/{id}")
    public R<Void> updateMajor(@PathVariable Long id, @Valid @RequestBody MajorSaveRequest request) {
        schoolService.updateMajor(id, request);
        return R.ok();
    }

    @Operation(summary = "删除专业")
    @RequirePermission("config:edit")
    @DeleteMapping("/majors/{id}")
    public R<Void> deleteMajor(@PathVariable Long id) {
        schoolService.deleteMajor(id);
        return R.ok();
    }
}
