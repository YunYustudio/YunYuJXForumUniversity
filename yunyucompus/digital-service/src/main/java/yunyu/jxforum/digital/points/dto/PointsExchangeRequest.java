package yunyu.jxforum.digital.points.dto;

import jakarta.validation.constraints.NotNull;

import lombok.Data;

/**
 * 积分兑换优惠券请求（用户端，{@code /api/points/exchange}）。
 */
@Data
public class PointsExchangeRequest {

    @NotNull
    private Long templateId;
}
