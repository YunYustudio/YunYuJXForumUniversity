package yunyu.jxforum.digital.activity.controller;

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
import yunyu.jxforum.digital.activity.dto.ActivityCreateRequest;
import yunyu.jxforum.digital.activity.dto.ActivityUpdateRequest;
import yunyu.jxforum.digital.activity.service.ActivityService;
import yunyu.jxforum.digital.activity.vo.ActivityVO;
import yunyu.jxforum.digital.admin.log.OperationLog;
import yunyu.jxforum.digital.support.auth.RequirePermission;

/**
 * 活动管理（管理后台）。网关：{@code /adminapi/activity/**} → {@code /api/admin/activity/**}（admin-digital 兜底）。
 */
@Tag(name = "A04-活动管理", description = "活动 CRUD")
@RestController
@RequestMapping("/api/admin/activity")
@Validated
@RequiredArgsConstructor
public class AdminActivityController {

    private final ActivityService activityService;

    @Operation(summary = "活动列表", description = "支持 keyword 标题/副标题模糊、id 精确筛选")
    @RequirePermission("activity:list")
    @GetMapping
    public R<PageResult<ActivityVO>> page(@RequestParam(defaultValue = "1") @Min(1) int page,
                                          @RequestParam(defaultValue = "20") @Min(1) int size,
                                          @RequestParam(required = false) String keyword,
                                          @RequestParam(required = false) Long id) {
        return R.ok(activityService.adminPage(page, size, keyword, id));
    }

    @Operation(summary = "新建活动")
    @OperationLog(module = "activity", action = "create", value = "新建活动")
    @RequirePermission("activity:edit")
    @PostMapping
    public R<ActivityVO> create(@Valid @RequestBody ActivityCreateRequest request) {
        return R.ok(activityService.create(request));
    }

    @Operation(summary = "编辑活动")
    @OperationLog(module = "activity", action = "update", value = "编辑活动")
    @RequirePermission("activity:edit")
    @PutMapping("/{id}")
    public R<ActivityVO> update(@PathVariable Long id, @Valid @RequestBody ActivityUpdateRequest request) {
        return R.ok(activityService.update(id, request));
    }

    @Operation(summary = "删除活动（软删）")
    @OperationLog(module = "activity", action = "delete", value = "删除活动")
    @RequirePermission("activity:edit")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        activityService.remove(id);
        return R.ok();
    }
}
