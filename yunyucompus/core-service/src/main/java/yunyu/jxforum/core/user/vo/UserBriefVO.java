package yunyu.jxforum.core.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.user.entity.User;

/**
 * 用户公开摘要（帖子作者、评论作者、关注列表等处复用）。
 * <p>只暴露可公开字段，<b>不含手机号/openId</b>。
 */
@Data
@Schema(description = "用户公开摘要")
public class UserBriefVO {

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "昵称")
    private String nickname;

    @Schema(description = "头像")
    private String avatar;

    @Schema(description = "性别")
    private String gender;

    public static UserBriefVO of(User user) {
        if (user == null) {
            return null;
        }
        UserBriefVO vo = new UserBriefVO();
        vo.setUserId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setGender(user.getGender());
        return vo;
    }
}
