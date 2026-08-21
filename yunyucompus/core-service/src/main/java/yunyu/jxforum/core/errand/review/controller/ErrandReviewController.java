package yunyu.jxforum.core.errand.review.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.errand.review.dto.ErrandReviewCreateRequest;
import yunyu.jxforum.core.errand.review.dto.ErrandReviewReplyRequest;
import yunyu.jxforum.core.errand.review.service.ErrandReviewService;
import yunyu.jxforum.core.errand.review.vo.ErrandReviewVO;
import yunyu.jxforum.core.support.auth.CurrentUserId;

/**
 * 跑腿评价（C 端）。网关映射：{@code /wechatapi/errand/**} → {@code /api/errand/**}。
 */
@Tag(name = "E03-跑腿评价", description = "评价订单 / 跑腿员回复")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ErrandReviewController {

    private final ErrandReviewService errandReviewService;

    @Operation(summary = "评价订单", description = "每订单一条，仅发单人")
    @PostMapping("/errand/order/{orderId}/review")
    public R<ErrandReviewVO> create(@CurrentUserId Long userId,
                                    @PathVariable Long orderId,
                                    @Valid @RequestBody ErrandReviewCreateRequest request) {
        return R.ok(errandReviewService.create(userId, orderId, request));
    }

    @Operation(summary = "跑腿员回复", description = "仅一次")
    @PutMapping("/errand/review/{reviewId}/reply")
    public R<ErrandReviewVO> reply(@CurrentUserId Long userId,
                                   @PathVariable Long reviewId,
                                   @Valid @RequestBody ErrandReviewReplyRequest request) {
        return R.ok(errandReviewService.reply(userId, reviewId, request));
    }
}
