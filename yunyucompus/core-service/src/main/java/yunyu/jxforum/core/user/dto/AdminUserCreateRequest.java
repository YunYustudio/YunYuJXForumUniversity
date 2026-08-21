package yunyu.jxforum.core.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 后台新增论坛用户入参。
 * <p>论坛用户主账号依赖微信 openId，后台手动建档时为占位 openId（sourceSystem=admin），
 * 该账号不会主动匹配微信登录，仅用于数据补录与管理。
 */
@Data
@Schema(description = "后台新增论坛用户入参")
public class AdminUserCreateRequest {

    @Schema(description = "昵称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "昵称必填")
    @Size(max = 64, message = "昵称最长 64 字")
    private String nickname;

    @Schema(description = "头像 URL")
    @Size(max = 512, message = "头像地址过长")
    private String avatar;

    @Schema(description = "手机号")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Schema(description = "性别 male/female")
    @Pattern(regexp = "^(male|female)$", message = "性别只能是 male 或 female")
    private String gender;

    @Schema(description = "角色，默认 user")
    @Pattern(regexp = "^(user|campus_admin)$", message = "角色只能是 user 或 campus_admin")
    private String role;

    @Schema(description = "状态，默认 active")
    @Pattern(regexp = "^(active|disabled|banned)$", message = "状态取值非法")
    private String status;

    @Schema(description = "学校 ID")
    private Long schoolId;

    @Schema(description = "校区 ID")
    private Long campusId;

    @Schema(description = "院系 ID")
    private Long collegeId;

    @Schema(description = "专业 ID")
    private Long majorId;

    @Schema(description = "学号")
    @Size(max = 64, message = "学号过长")
    private String studentId;

    @Schema(description = "班级")
    @Size(max = 64, message = "班级过长")
    private String className;

    @Schema(description = "学历")
    @Size(max = 32, message = "学历过长")
    private String education;

    @Schema(description = "入学年份，如 2024")
    @Size(max = 8, message = "入学年份过长")
    private String enrollYear;

    @Schema(description = "年级")
    @Size(max = 32, message = "年级过长")
    private String grade;

    @Schema(description = "个人简介")
    @Size(max = 256, message = "个人简介最长 256 字")
    private String bio;
}
