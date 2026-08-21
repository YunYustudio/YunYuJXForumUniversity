package yunyu.jxforum.digital.guide.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.admin.log.OperationLog;
import yunyu.jxforum.digital.guide.dto.CampusGuideCreateRequest;
import yunyu.jxforum.digital.guide.dto.CampusGuideUpdateRequest;
import yunyu.jxforum.digital.guide.service.CampusGuideService;
import yunyu.jxforum.digital.guide.vo.CampusGuideVO;
import yunyu.jxforum.digital.support.auth.RequirePermission;

/**
 * 校园指南管理（管理后台）。网关：{@code /adminapi/guide/**} → {@code /api/admin/guide/**}（admin-digital 兜底）。
 */
@Tag(name = "A06-校园指南管理", description = "指南内容 CRUD")
@RestController
@RequestMapping("/api/admin/guide")
@Validated
@RequiredArgsConstructor
public class AdminGuideController {

    private final CampusGuideService guideService;

    @Operation(summary = "内容列表")
    @RequirePermission("guide:list")
    @GetMapping
    public R<PageResult<CampusGuideVO>> page(@RequestParam(defaultValue = "1") @Min(1) int page,
                                             @RequestParam(defaultValue = "20") @Min(1) int size) {
        return R.ok(guideService.adminPage(page, size));
    }

    @Operation(summary = "新建内容")
    @OperationLog(module = "guide", action = "create", value = "新建指南内容")
    @RequirePermission("guide:edit")
    @PostMapping
    public R<CampusGuideVO> create(@Valid @RequestBody CampusGuideCreateRequest request) {
        return R.ok(guideService.create(request));
    }

    @Operation(summary = "编辑内容")
    @OperationLog(module = "guide", action = "update", value = "编辑指南内容")
    @RequirePermission("guide:edit")
    @PutMapping("/{id}")
    public R<CampusGuideVO> update(@PathVariable Long id, @Valid @RequestBody CampusGuideUpdateRequest request) {
        return R.ok(guideService.update(id, request));
    }

    @Operation(summary = "删除内容（软删）")
    @OperationLog(module = "guide", action = "delete", value = "删除指南内容")
    @RequirePermission("guide:edit")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        guideService.remove(id);
        return R.ok();
    }
}
