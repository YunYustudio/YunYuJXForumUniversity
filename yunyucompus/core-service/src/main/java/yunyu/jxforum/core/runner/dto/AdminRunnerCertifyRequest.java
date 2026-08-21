package yunyu.jxforum.core.runner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Data;

/**
 * 后台审核跑腿员认证（approve / reject）。
 */
@Data
public class AdminRunnerCertifyRequest {

    /** approved / rejected。 */
    @NotBlank
    private String status;

    @Size(max = 256)
    private String rejectReason;
}
