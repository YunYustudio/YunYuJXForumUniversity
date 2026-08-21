package yunyu.jxforum.core.errand.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Data;

/**
 * 评价订单入参（设计文档 4.2）。每订单一条；评分 1-5，应用层校验范围。
 */
@Data
public class ErrandReviewCreateRequest {

    @NotNull
    @Min(1)
    @Max(5)
    private Integer overallRating;

    @Min(1)
    @Max(5)
    private Integer speedRating;

    @Min(1)
    @Max(5)
    private Integer attitudeRating;

    @Min(1)
    @Max(5)
    private Integer integrityRating;

    @Size(max = 500)
    private String content;

    /** 评价图片（JSON 文本）。 */
    private String images;

    private Boolean anonymous;
}
