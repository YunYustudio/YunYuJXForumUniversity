package yunyu.jxforum.core.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.user.entity.User;
import yunyu.jxforum.core.user.entity.UserProfile;

/**
 * 「我的」资料出参：用户主表 + 扩展资料合并。
 * <p>手机号脱敏为 {@code 138****8000}，openId / unionId 一律不下发。
 */
@Data
@Schema(description = "用户资料（主表+扩展表合并）")
public class UserProfileVO {

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "性别")
    private String gender;

    @Schema(description = "手机号（脱敏）")
    private String phoneMasked;

    @Schema(description = "是否已绑定手机号")
    private Boolean phoneBound;

    @Schema(description = "角色")
    private String role;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "最后登录时间（毫秒时间戳）")
    private Long lastLoginAt;

    @Schema(description = "注册时间（毫秒时间戳）")
    private Long createdAt;

    @Schema(description = "学校ID")
    private Long schoolId;

    @Schema(description = "校区ID")
    private Long campusId;

    @Schema(description = "院系ID")
    private Long collegeId;

    @Schema(description = "专业ID")
    private Long majorId;

    @Schema(description = "学号")
    private String studentId;

    @Schema(description = "班级")
    private String className;

    @Schema(description = "学历")
    private String education;

    @Schema(description = "入学年份")
    private String enrollYear;

    @Schema(description = "年级")
    private String grade;

    @Schema(description = "个人简介")
    private String bio;

    @Schema(description = "免费切换校区是否已用（0/1）")
    private Integer campusSwitchFreeUsed;

    public static UserProfileVO merge(User user, UserProfile profile) {
        UserProfileVO vo = new UserProfileVO();
        vo.setUserId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setGender(user.getGender());
        vo.setPhoneMasked(maskPhone(user.getPhone()));
        vo.setPhoneBound(user.getPhone() != null && !user.getPhone().isBlank());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setLastLoginAt(user.getLastLoginAt());
        vo.setCreatedAt(user.getCreatedAt());
        if (profile != null) {
            vo.setSchoolId(profile.getSchoolId());
            vo.setCampusId(profile.getCampusId());
            vo.setCollegeId(profile.getCollegeId());
            vo.setMajorId(profile.getMajorId());
            vo.setStudentId(profile.getStudentId());
            vo.setClassName(profile.getClassName());
            vo.setEducation(profile.getEducation());
            vo.setEnrollYear(profile.getEnrollYear());
            vo.setGrade(profile.getGrade());
            vo.setBio(profile.getBio());
            vo.setCampusSwitchFreeUsed(profile.getCampusSwitchFreeUsed());
        }
        return vo;
    }

    /** 手机号脱敏：保留前 3 后 4。 */
    public static String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return null;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
