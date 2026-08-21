package yunyu.jxforum.core.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.user.entity.User;
import yunyu.jxforum.core.user.entity.UserProfile;

/**
 * 后台论坛用户列表行。
 * <p>后台需要看到手机号用于客服联系，但仍做脱敏；完整手机号需另建带审计的专用接口。
 */
@Data
@Schema(description = "后台论坛用户")
public class AdminUserVO {

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "手机号（脱敏）")
    private String phoneMasked;

    @Schema(description = "角色")
    private String role;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "学校ID")
    private Long schoolId;

    @Schema(description = "校区ID")
    private Long campusId;

    @Schema(description = "学号")
    private String studentId;

    @Schema(description = "最后登录时间")
    private Long lastLoginAt;

    @Schema(description = "注册时间")
    private Long createdAt;

    public static AdminUserVO of(User user, UserProfile profile) {
        AdminUserVO vo = new AdminUserVO();
        vo.setUserId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setPhoneMasked(UserProfileVO.maskPhone(user.getPhone()));
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setLastLoginAt(user.getLastLoginAt());
        vo.setCreatedAt(user.getCreatedAt());
        if (profile != null) {
            vo.setSchoolId(profile.getSchoolId());
            vo.setCampusId(profile.getCampusId());
            vo.setStudentId(profile.getStudentId());
        }
        return vo;
    }
}
