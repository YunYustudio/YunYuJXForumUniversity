package yunyu.jxforum.core.errand.review.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Data;

/**
 * 跑腿员回复评价入参（设计文档 4.2，仅一次）。
 */
@Data
public class ErrandReviewReplyRequest {

    @NotBlank
    @Size(max = 500)
    private String runnerReply;
}
