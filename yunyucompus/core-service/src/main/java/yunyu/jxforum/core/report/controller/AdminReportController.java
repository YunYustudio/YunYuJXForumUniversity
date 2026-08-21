package yunyu.jxforum.core.report.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.report.dto.AdminReportHandleRequest;
import yunyu.jxforum.core.report.dto.AdminReportQuery;
import yunyu.jxforum.core.report.service.ReportService;
import yunyu.jxforum.core.report.vo.AdminReportVO;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.auth.RequirePermission;

/**
 * 管理后台 —— 举报处理。
 * <p>网关映射：{@code /adminapi/report/**} → {@code /api/admin/report/**}。
 * <p>本接口只改举报单状态；内容下架请走 {@code /adminapi/post/{id}/status} 或 {@code /adminapi/comment/{id}}。
 */
@Tag(name = "A07-后台/举报", description = "举报检索 / 处理")
@RestController
@RequestMapping("/api/admin/report")
@RequiredArgsConstructor
public class AdminReportController {

    private final ReportService reportService;

    @Operation(summary = "举报分页", description = "默认待处理优先；列表直接带被举报内容摘要与作者")
    @RequirePermission("report:list")
    @GetMapping
    public R<PageResult<AdminReportVO>> page(@Valid AdminReportQuery query) {
        return R.ok(reportService.adminPage(query));
    }

    @Operation(summary = "举报详情")
    @RequirePermission("report:list")
    @GetMapping("/{reportId}")
    public R<AdminReportVO> detail(@PathVariable Long reportId) {
        return R.ok(reportService.adminDetail(reportId));
    }

    @Operation(summary = "处理举报", description = "status=processing|resolved|rejected；闭环后发事件通知举报人")
    @RequirePermission("report:handle")
    @PutMapping("/{reportId}/handle")
    public R<Void> handle(@CurrentUserId(required = false) Long adminId,
                          @PathVariable Long reportId,
                          @Valid @RequestBody AdminReportHandleRequest request) {
        reportService.adminHandle(adminId, reportId, request);
        return R.ok();
    }
}
