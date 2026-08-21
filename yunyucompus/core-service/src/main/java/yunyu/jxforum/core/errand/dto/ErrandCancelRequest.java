package yunyu.jxforum.core.errand.dto;

import jakarta.validation.constraints.Size;

import lombok.Data;

/**
 * 取消订单入参（设计文档 4.1）。
 */
@Data
public class ErrandCancelRequest {

    @Size(max = 128)
    private String reason;
}
