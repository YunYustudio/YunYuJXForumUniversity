package yunyu.jxforum.core.report.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.report.dto.ReportCreateRequest;
import yunyu.jxforum.core.report.service.ReportService;
import yunyu.jxforum.core.report.vo.ReportVO;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.support.idempotent.Idempotent;

/**
 * 举报模块（小程序端）。
 * <p>网关映射：{@code /wechatapi/report/**} → {@code /api/report/**}（走 core 兜底路由）。
 */
@Tag(name = "06-举报", description = "举报帖子 / 评论，查看我的举报")
@RestController
@RequestMapping("/api/report")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @Operation(summary = "提交举报",
            description = "targetType=post|comment，reason=spam|porn|illegal|abuse|other；"
                    + "同一对象已有未处理举报时返回 BIZ_REPORT_DUPLICATED")
    @Idempotent(biz = "report-create")
    @PostMapping
    public R<Long> create(@CurrentUserId Long userId, @Valid @RequestBody ReportCreateRequest request) {
        return R.ok(reportService.create(userId, request));
    }

    @Operation(summary = "我的举报", description = "含处理状态与处理备注")
    @GetMapping("/mine")
    public R<PageResult<ReportVO>> mine(@CurrentUserId Long userId, @Valid PageQuery query) {
        return R.ok(reportService.mine(userId, query));
    }

    @Operation(summary = "我的举报详情",
            description = "含被举报内容摘要、作者昵称与是否下架；他人举报返回 BIZ_REPORT_NOT_FOUND")
    @GetMapping("/{reportId}")
    public R<ReportVO> detail(@CurrentUserId Long userId, @PathVariable Long reportId) {
        return R.ok(reportService.mineDetail(userId, reportId));
    }
}
