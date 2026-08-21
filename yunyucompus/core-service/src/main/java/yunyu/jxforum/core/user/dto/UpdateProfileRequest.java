package yunyu.jxforum.core.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新资料入参。
 * <p>全部字段可选：只更新传入的非 null 字段（前端可局部提交）。
 */
@Data
@Schema(description = "更新用户资料入参")
public class UpdateProfileRequest {

    @Schema(description = "昵称")
    @Size(max = 64, message = "昵称最长 64 字")
    private String nickname;

    @Schema(description = "头像 URL")
    @Size(max = 512, message = "头像地址过长")
    private String avatar;

    @Schema(description = "性别 male/female")
    @Pattern(regexp = "^(male|female)$", message = "性别只能是 male 或 female")
    private String gender;

    @Schema(description = "手机号")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Schema(description = "学校 ID")
    private Long schoolId;

    @Schema(description = "校区 ID（切换校区请走 /api/user/switch-campus）")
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
