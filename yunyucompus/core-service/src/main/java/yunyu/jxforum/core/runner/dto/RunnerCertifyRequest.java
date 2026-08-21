package yunyu.jxforum.core.runner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import lombok.Data;

/**
 * 校园认证申请入参（设计文档 4.3）。仅校园认证；实名认证通过 {@code RealnameCertifyRequest} 单独提交。
 */
@Data
public class RunnerCertifyRequest {

    @NotNull
    private Long schoolId;

    private Long campusId;

    @NotBlank
    @Size(max = 64)
    private String studentId;
}
