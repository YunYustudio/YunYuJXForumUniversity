package yunyu.jxforum.core.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 后台论坛用户列表查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "后台论坛用户查询条件")
public class AdminUserQuery extends PageQuery {

    @Schema(description = "关键词：昵称 / 手机号 模糊匹配（兼容旧版，优先使用下方独立字段）")
    @Size(max = 64, message = "关键词过长")
    private String keyword;

    @Schema(description = "昵称 模糊匹配")
    @Size(max = 64, message = "昵称过长")
    private String nickname;

    @Schema(description = "手机号 模糊匹配")
    @Size(max = 32, message = "手机号过长")
    private String phone;

    @Schema(description = "学号 模糊匹配（存于用户扩展资料表）")
    @Size(max = 64, message = "学号过长")
    private String studentId;

    @Schema(description = "用户 ID 精确筛选（下拉选用户后按 ID 查询）")
    private Long userId;

    @Schema(description = "状态 active/disabled/banned")
    @Pattern(regexp = "^(active|disabled|banned)$", message = "状态取值非法")
    private String status;

    @Schema(description = "学校 ID")
    private Long schoolId;

    @Schema(description = "校区 ID")
    private Long campusId;
}
