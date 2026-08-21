package yunyu.jxforum.core.errand.review.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.errand.review.dto.AdminErrandReviewQuery;
import yunyu.jxforum.core.errand.review.service.ErrandReviewService;
import yunyu.jxforum.core.errand.review.vo.ErrandReviewVO;
import yunyu.jxforum.core.support.auth.RequirePermission;

/**
 * 管理后台 —— 跑腿评价。网关映射：{@code /adminapi/errand/review/**} → {@code /api/admin/errand/review/**}。
 */
@Tag(name = "E04-后台/跑腿评价", description = "评价分页")
@RestController
@RequestMapping("/api/admin/errand/review")
@RequiredArgsConstructor
public class AdminErrandReviewController {

    private final ErrandReviewService errandReviewService;

    @Operation(summary = "评价分页")
    @RequirePermission("errand:list")
    @GetMapping
    public R<PageResult<ErrandReviewVO>> page(@Valid AdminErrandReviewQuery query) {
        return R.ok(errandReviewService.adminPage(query));
    }
}
