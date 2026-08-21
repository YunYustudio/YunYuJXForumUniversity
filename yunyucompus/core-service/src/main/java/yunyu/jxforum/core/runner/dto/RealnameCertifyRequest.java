package yunyu.jxforum.core.runner.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Data;

/**
 * 实名认证申请入参（设计文档 4.19 runner_identity）。
 * <p>身份证号明文仅用于第三方核验 + HMAC 摘要，核验完成后<b>绝不落库</b>明文。
 */
@Data
public class RealnameCertifyRequest {

    @NotBlank
    @Size(max = 64)
    private String realName;

    @NotBlank
    @Pattern(regexp = "^\\d{17}[\\dXx]$", message = "身份证号格式不正确")
    private String idCard;

    @NotBlank
    @Size(max = 32)
    private String consentVersion;
}
