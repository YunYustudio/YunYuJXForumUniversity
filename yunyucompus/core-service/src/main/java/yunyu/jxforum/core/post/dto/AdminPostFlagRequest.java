package yunyu.jxforum.core.post.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 后台运营标记入参：置顶 / 精选 / 热门（设计文档 3.1 职责）。
 * <p>三个字段均可为 null，表示本次不改动该标记。
 */
@Data
@Schema(description = "后台帖子运营标记")
public class AdminPostFlagRequest {

    @Schema(description = "是否置顶：0/1")
    private Integer pinned;

    @Schema(description = "是否精选：0/1")
    private Integer featured;

    @Schema(description = "运营热门标记：0/1；保留兼容，不影响自动热榜排名")
    private Integer trending;
}
