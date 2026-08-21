package yunyu.jxforum.core.errand.dto;

import jakarta.validation.constraints.Size;

import lombok.Data;

/**
 * 提交完成凭证入参（设计文档 4.1 POST /api/errand/order/{id}/deliver）。
 * <p>finishImages 由前端传原始 JSON 文本，直接落库（json 字段）。
 */
@Data
public class ErrandDeliverRequest {

    @Size(max = 512)
    private String finishRemark;

    private String finishImages;
}
