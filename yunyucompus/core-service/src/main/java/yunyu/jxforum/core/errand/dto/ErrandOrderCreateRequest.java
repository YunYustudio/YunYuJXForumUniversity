package yunyu.jxforum.core.errand.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 发布跑腿订单入参（设计文档 4.1）。
 * <p>金额全程整数分；平台按 sys_config 费率收取信息服务费（交平台运营），优惠券可免手续费。
 */
@Data
public class ErrandOrderCreateRequest {

    @NotBlank
    @Size(max = 128)
    private String title;

    @NotBlank
    @Size(max = 20)
    @Schema(description = "跑腿类型：FETCH=代取 / SEND=代送 / HELP=代办")
    private String type;

    @NotNull
    @Min(1)
    private Integer priceFen;

    @NotBlank
    @Size(max = 256)
    private String pickup;

    @NotBlank
    @Size(max = 256)
    private String delivery;

    private BigDecimal pickupLatitude;

    private BigDecimal pickupLongitude;

    private BigDecimal deliveryLatitude;

    private BigDecimal deliveryLongitude;

    @Size(max = 512)
    private String detail;

    @NotNull
    private Long schoolId;

    private Long campusId;

    /** 接单截止分钟数（相对现在），默认 60；超时扫描据此取消。 */
    @Min(1)
    private Integer deadlineMins;

    /** 优惠券 ID（「免手续费」券：仅当 sys_config.errand_coupon_waiver_enabled 开启时，非空 couponId 才免手续费，见 computeCommission）。 */
    private Long couponId;
}
