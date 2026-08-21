package yunyu.jxforum.core.post.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.post.dto.FeedQuery;
import yunyu.jxforum.core.post.service.PostService;
import yunyu.jxforum.core.post.vo.PostVO;
import yunyu.jxforum.core.support.auth.CurrentUserId;

/**
 * 信息流（设计文档 3.1：{@code GET /api/feed?schoolId=&campusId=}）。
 * <p>路径与帖子模块分开，是因为它在网关侧就是独立入口 {@code /wechatapi/feed}。
 * <p>游客可访问：不传 token 时必须显式带 schoolId/campusId，否则拿到的是全站流。
 */
@Tag(name = "04-帖子", description = "信息流")
@RestController
@RequestMapping("/api/feed")
@RequiredArgsConstructor
public class FeedController {

    private final PostService postService;

    @Operation(summary = "信息流",
            description = "按学校+校区+status 分页；登录用户不传学校校区时取本人归属；自动过滤拉黑关系")
    @GetMapping
    public R<PageResult<PostVO>> feed(@CurrentUserId(required = false) Long userId,
                                      @Valid FeedQuery query) {
        return R.ok(postService.feed(userId, query));
    }
}
