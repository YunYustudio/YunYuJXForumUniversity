package yunyu.jxforum.core.social.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 我与目标用户的社交关系（个人主页头部展示用）。
 */
@Data
@Schema(description = "社交关系")
public class RelationVO {

    @Schema(description = "目标用户ID")
    private Long targetUserId;

    @Schema(description = "我是否关注了 TA")
    private boolean following;

    @Schema(description = "TA 是否关注了我")
    private boolean followedByTarget;

    @Schema(description = "是否互相关注")
    private boolean mutual;

    @Schema(description = "我是否拉黑了 TA")
    private boolean blocking;

    @Schema(description = "TA 是否拉黑了我")
    private boolean blockedByTarget;

    @Schema(description = "TA 的关注数")
    private long followingCount;

    @Schema(description = "TA 的粉丝数")
    private long followerCount;
}
