package yunyu.jxforum.core.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.user.entity.User;

/**
 * 登录出参：token + 用户摘要。
 */
@Data
@Schema(description = "登录结果")
public class UserLoginVO {

    @Schema(description = "JWT，后续请求放在 Authorization: Bearer <token>")
    private String token;

    @Schema(description = "token 有效期（毫秒）")
    private Long expiresIn;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "角色 user/campus_admin")
    private String role;

    @Schema(description = "是否本次新注册")
    private Boolean newUser;

    @Schema(description = "当前校区ID，未设置为 null（前端需引导选校区）")
    private Long campusId;

    public static UserLoginVO of(String token, long expiresIn, User user, boolean newUser, Long campusId) {
        UserLoginVO vo = new UserLoginVO();
        vo.setToken(token);
        vo.setExpiresIn(expiresIn);
        vo.setUserId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setNewUser(newUser);
        vo.setCampusId(campusId);
        return vo;
    }
}
