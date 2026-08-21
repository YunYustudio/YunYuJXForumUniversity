package yunyu.jxforum.core.runner.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.runner.dto.AdminRunnerCertifyRequest;
import yunyu.jxforum.core.runner.dto.RunnerProfileQuery;
import yunyu.jxforum.core.runner.service.RunnerService;
import yunyu.jxforum.core.runner.vo.RunnerProfileVO;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.auth.RequirePermission;

/**
 * 管理后台 —— 跑腿员认证审核。网关映射：{@code /adminapi/runner/**} → {@code /api/admin/runner/**}。
 */
@Tag(name = "F02-后台/跑腿员", description = "认证分页 / 审核")
@RestController
@RequestMapping("/api/admin/runner")
@RequiredArgsConstructor
public class AdminRunnerController {

    private final RunnerService runnerService;

    @Operation(summary = "跑腿员分页")
    @RequirePermission("errand:list")
    @GetMapping
    public R<PageResult<RunnerProfileVO>> page(@Valid RunnerProfileQuery query) {
        return R.ok(runnerService.adminPage(query));
    }

    @Operation(summary = "审核认证", description = "approve / reject")
    @RequirePermission("errand:handle")
    @PutMapping("/{id}")
    public R<Void> handle(@CurrentUserId(required = false) Long adminId,
                          @PathVariable Long id,
                          @Valid @RequestBody AdminRunnerCertifyRequest request) {
        runnerService.adminHandle(adminId, id, request);
        return R.ok();
    }
}
