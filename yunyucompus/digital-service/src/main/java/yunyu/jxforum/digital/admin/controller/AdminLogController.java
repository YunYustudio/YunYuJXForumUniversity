package yunyu.jxforum.digital.admin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.admin.service.OperationLogService;
import yunyu.jxforum.digital.admin.vo.OperationLogVO;
import yunyu.jxforum.digital.support.auth.RequirePermission;

/**
 * 操作审计日志查询（只读）。网关：{@code /adminapi/logs} → {@code /api/admin/logs}。
 */
@Tag(name = "A10-操作日志", description = "AOP 采集的后台操作留痕")
@RestController
@RequestMapping("/api/admin/logs")
@Validated
@RequiredArgsConstructor
public class AdminLogController {

    private final OperationLogService operationLogService;

    @Operation(summary = "日志分页")
    @RequirePermission("log:list")
    @GetMapping
    public R<PageResult<OperationLogVO>> page(@RequestParam(defaultValue = "1") @Min(1) int page,
                                              @RequestParam(defaultValue = "20") @Min(1) int size,
                                              @RequestParam(required = false) String module,
                                              @RequestParam(required = false) Long operatorId) {
        return R.ok(operationLogService.page(page, size, module, operatorId));
    }
}
