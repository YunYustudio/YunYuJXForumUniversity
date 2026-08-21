package yunyu.jxforum.digital.points.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 内部积分变动请求（core → digital，{@code /api/internal/points/deduct|change}）。
 * <p>字段与 core {@code PointsClientImpl.deduct} 发送体对齐：userId / points / bizType / bizId。
 */
public class PointsChangeRequest {

    @NotNull
    private Long userId;

    /** 变动量（正数=加，负数或不传符号由调用方决定；deduct 时传正数表示扣减）。 */
    @NotNull
    private Integer points;

    /** 业务类型（作为 points_record.source），如 campus_switch / checkin / post / reward。 */
    @NotNull
    private String bizType;

    /** 关联业务 ID（订单号 / 活动 ID）。 */
    private String bizId;

    /** 变动说明。 */
    private String description;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Integer getPoints() {
        return points;
    }

    public void setPoints(Integer points) {
        this.points = points;
    }

    public String getBizType() {
        return bizType;
    }

    public void setBizType(String bizType) {
        this.bizType = bizType;
    }

    public String getBizId() {
        return bizId;
    }

    public void setBizId(String bizId) {
        this.bizId = bizId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
