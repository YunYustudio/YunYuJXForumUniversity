package yunyu.jxforum.core.post.controller;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.post.service.PostPushService;
import yunyu.jxforum.core.post.vo.PostDetailVO;
import yunyu.jxforum.core.post.vo.PostPushVO;

/**
 * 帖子内部接口（digital-service 企微推送链路专用）。
 * <p>路径 {@code /api/internal/**} 由网关拦截公网直达，core 侧 {@code InternalAuthInterceptor} 强校验
 * {@code X-Internal-Token}，不接受 JWT。
 */
@Tag(name = "I01-内部-帖子推送", description = "待推列表 / 推送回写（服务间调用）")
@RestController
@RequestMapping("/api/internal/posts")
@RequiredArgsConstructor
public class InternalPostController {

    private final PostPushService postPushService;

    @Operation(summary = "待推送帖子", description = "wecom_pushed=0 且已发布审核通过，按创建时间正序")
    @GetMapping("/pending-push")
    public R<List<PostPushVO>> pendingPush(@RequestParam(required = false) Integer limit,
                                           @RequestParam(required = false) Long sinceAt) {
        return R.ok(postPushService.pendingPush(limit, sinceAt));
    }

    @Operation(summary = "单帖推送摘要", description = "补推场景使用，帖子不存在返回 null")
    @GetMapping("/{postId}/push-detail")
    public R<PostPushVO> pushDetail(@PathVariable Long postId) {
        return R.ok(postPushService.pushDetail(postId));
    }

    @Operation(summary = "帖子完整详情", description = "桌面推送助手「已推送」页用，游客视角")
    @GetMapping("/{postId}/detail")
    public R<PostDetailVO> detail(@PathVariable Long postId) {
        return R.ok(postPushService.detail(postId));
    }

    @Operation(summary = "批量回写已推送", description = "幂等，返回受影响行数")
    @PostMapping("/wecom-pushed")
    public R<Integer> markPushed(@RequestBody Map<String, List<Long>> body) {
        List<Long> postIds = body == null ? null : body.get("postIds");
        return R.ok(postPushService.markPushed(postIds));
    }
}
