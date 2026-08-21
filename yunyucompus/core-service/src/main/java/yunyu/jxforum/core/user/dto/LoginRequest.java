package yunyu.jxforum.core.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 微信登录入参。
 */
@Data
@Schema(description = "微信登录入参")
public class LoginRequest {

    @Schema(description = "wx.login() 返回的临时凭证 code", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "登录凭证 code 必填")
    @Size(max = 128, message = "登录凭证 code 过长")
    private String code;

    @Schema(description = "微信昵称（可选，首次注册时写入）")
    @Size(max = 64, message = "昵称过长")
    private String nickname;

    @Schema(description = "微信头像 URL（可选，首次注册时写入）")
    @Size(max = 512, message = "头像地址过长")
    private String avatar;
}
