package yunyu.jxforum.core.social.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.social.service.SocialService;
import yunyu.jxforum.core.social.vo.RelationVO;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.support.auth.CurrentUserId;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 社交关系模块（小程序端）。
 * <p>网关映射：{@code /wechatapi/user/**} → {@code /api/user/**}。
 * <p>关注/拉黑均为幂等接口，重复调用不报错；取消操作物理删除。
 */
@Tag(name = "03-社交关系", description = "关注 / 取关 / 拉黑 / 关注列表")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class SocialController {

    private final SocialService socialService;

    @Operation(summary = "关注用户", description = "幂等；存在拉黑关系时拒绝")
    @PostMapping("/follow/{targetUserId}")
    public R<Void> follow(@CurrentUserId Long userId, @PathVariable Long targetUserId) {
        socialService.follow(userId, targetUserId);
        return R.ok();
    }

    @Operation(summary = "取消关注", description = "幂等，物理删除关系行")
    @DeleteMapping("/follow/{targetUserId}")
    public R<Void> unfollow(@CurrentUserId Long userId, @PathVariable Long targetUserId) {
        socialService.unfollow(userId, targetUserId);
        return R.ok();
    }

    @Operation(summary = "拉黑用户", description = "幂等；同时解除双向关注")
    @PostMapping("/block/{targetUserId}")
    public R<Void> block(@CurrentUserId Long userId, @PathVariable Long targetUserId) {
        socialService.block(userId, targetUserId);
        return R.ok();
    }

    @Operation(summary = "取消拉黑", description = "幂等，物理删除关系行")
    @DeleteMapping("/block/{targetUserId}")
    public R<Void> unblock(@CurrentUserId Long userId, @PathVariable Long targetUserId) {
        socialService.unblock(userId, targetUserId);
        return R.ok();
    }

    @Operation(summary = "我关注的人")
    @GetMapping("/following")
    public R<PageResult<UserBriefVO>> following(@CurrentUserId Long userId, @Valid PageQuery query) {
        return R.ok(socialService.following(userId, query));
    }

    @Operation(summary = "我的粉丝")
    @GetMapping("/followers")
    public R<PageResult<UserBriefVO>> followers(@CurrentUserId Long userId, @Valid PageQuery query) {
        return R.ok(socialService.followers(userId, query));
    }

    @Operation(summary = "我拉黑的人")
    @GetMapping("/blocked")
    public R<PageResult<UserBriefVO>> blocked(@CurrentUserId Long userId, @Valid PageQuery query) {
        return R.ok(socialService.blocked(userId, query));
    }

    @Operation(summary = "与目标用户的关系", description = "游客可访问，仅返回对方的关注数/粉丝数")
    @GetMapping("/relation/{targetUserId}")
    public R<RelationVO> relation(@CurrentUserId(required = false) Long userId,
                                  @PathVariable Long targetUserId) {
        return R.ok(socialService.relation(userId, targetUserId));
    }
}
