package yunyu.jxforum.core.post.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 发帖结果。
 * <p>命中「待审」时接口仍返回成功，前端据 {@code status} 提示「审核中，通过后自动展示」；
 * 命中「拦截」直接抛 {@code BIZ_POST_BLOCKED}，不会走到这里。
 */
@Data
@Schema(description = "发帖结果")
public class PostPublishVO {

    @Schema(description = "帖子ID")
    private Long postId;

    @Schema(description = "帖子状态：published 已发布 / pending 待审核")
    private String status;

    @Schema(description = "内容安全状态：pass / review")
    private String auditStatus;

    @Schema(description = "前端提示语")
    private String message;

    public static PostPublishVO of(Long postId, String status, String auditStatus, String message) {
        PostPublishVO vo = new PostPublishVO();
        vo.setPostId(postId);
        vo.setStatus(status);
        vo.setAuditStatus(auditStatus);
        vo.setMessage(message);
        return vo;
    }
}
