package yunyu.jxforum.digital.points.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.points.dto.PointsChangeRequest;
import yunyu.jxforum.digital.points.service.PointsService;

/**
 * 积分内部端点（服务间调用，core → digital）。
 * <p>路径 {@code /api/internal/points/**} 由网关 {@code InternalPathGuardFilter} 拦截公网直达；
 * digital 侧 {@link yunyu.jxforum.digital.support.auth.AdminAuthInterceptor} 校验 {@code X-Internal-Token}。
 * <p>字段对齐 core {@code PointsClientImpl.deduct} 发送体（userId / points / bizType / bizId）。
 */
@Slf4j
@Tag(name = "P0-内部-积分", description = "core → digital 积分扣减 / 入账")
@RestController
@RequestMapping("/api/internal/points")
@RequiredArgsConstructor
public class InternalPointsController {

    private final PointsService pointsService;

    @Operation(summary = "积分扣减（内部）", description = "points 为正数表示扣减；余额不足抛 POINTS_BALANCE_NOT_ENOUGH")
    @PostMapping("/deduct")
    public R<Void> deduct(@Valid @RequestBody PointsChangeRequest request) {
        pointsService.deduct(request.getUserId(), request.getPoints(),
                request.getBizType(), request.getBizId(), request.getDescription());
        return R.ok();
    }

    @Operation(summary = "积分入账（内部）", description = "points 为正数表示增加；签到/发帖/活动奖励等")
    @PostMapping("/change")
    public R<Void> change(@Valid @RequestBody PointsChangeRequest request) {
        pointsService.earn(request.getUserId(), request.getPoints(),
                request.getBizType(), request.getBizId(), request.getDescription());
        return R.ok();
    }
}
