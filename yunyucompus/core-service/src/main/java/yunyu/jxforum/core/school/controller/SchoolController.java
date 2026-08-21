package yunyu.jxforum.core.school.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.school.service.SchoolService;
import yunyu.jxforum.core.school.vo.CampusVO;
import yunyu.jxforum.core.school.vo.CollegeVO;
import yunyu.jxforum.core.school.vo.SchoolTreeVO;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.user.dto.SwitchCampusRequest;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.SwitchCampusVO;
import java.util.Map;

/**
 * 学校校区模块（小程序端，只读）。
 * <p>网关映射：{@code /wechatapi/schools/**} → {@code /api/schools/**}。
 * <p>基础数据接口，<b>游客可访问</b>（注册引导页需要先选学校）。
 */
@Tag(name = "02-学校校区", description = "学校/校区/院系/专业树形基础数据")
@RestController
@RequestMapping("/api/schools")
@RequiredArgsConstructor
public class SchoolController {

    private final SchoolService schoolService;
    private final UserService userService;

    @GetMapping("/list")
    public R<Map<String, Object>> list(@CurrentUserId(required = false) Long userId) {
        var tree = schoolService.tree();
        var profile = userId == null ? null : userService.getMergedProfile(userId);
        return R.ok(Map.of("schools", tree,
                "currentSchoolId", profile == null || profile.getSchoolId() == null ? 0L : profile.getSchoolId(),
                "currentCampusId", profile == null || profile.getCampusId() == null ? 0L : profile.getCampusId()));
    }

    @GetMapping("/free-switch-count")
    public R<Map<String, Integer>> freeSwitchCount(@CurrentUserId Long userId) {
        return R.ok(Map.of("remaining", 1));
    }

    @PostMapping("/switch")
    public R<SwitchCampusVO> switchCampus(@CurrentUserId Long userId, @Valid @RequestBody SwitchCampusRequest request) {
        return R.ok(userService.switchCampus(userId, request));
    }

    @PostMapping("/request-switch")
    public R<SwitchCampusVO> requestSwitch(@CurrentUserId Long userId, @Valid @RequestBody SwitchCampusRequest request) {
        return R.ok(userService.switchCampus(userId, request));
    }


    @Operation(summary = "学校四层树", description = "学校→校区 / 学校→院系→专业，仅含启用节点，Redis 缓存 1 小时")
    @GetMapping("/tree")
    public R<List<SchoolTreeVO>> tree() {
        return R.ok(schoolService.tree());
    }

    @Operation(summary = "校区列表", description = "级联选择器用，命中整树缓存不额外查库")
    @GetMapping("/{schoolId}/campuses")
    public R<List<CampusVO>> campuses(@PathVariable Long schoolId) {
        return R.ok(schoolService.campusesOf(schoolId));
    }

    @Operation(summary = "院系（含专业）列表")
    @GetMapping("/{schoolId}/colleges")
    public R<List<CollegeVO>> colleges(@PathVariable Long schoolId) {
        return R.ok(schoolService.collegesOf(schoolId));
    }
}
