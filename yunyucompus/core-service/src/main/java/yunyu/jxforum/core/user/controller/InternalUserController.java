package yunyu.jxforum.core.user.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.core.user.entity.User;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.UserContactVO;

/**
 * 用户内部接口（digital-service 下发订阅消息需要 openid）。
 * <p>走 {@link UserService#requireActiveUser(Long)}：被禁用/封禁的账号直接抛异常，天然阻断"给封号用户推消息"。
 */
@Tag(name = "I02-内部-用户", description = "openid 查询（服务间调用）")
@RestController
@RequestMapping("/api/internal/users")
@RequiredArgsConstructor
public class InternalUserController {

    private final UserService userService;

    @Operation(summary = "用户推送联系方式", description = "返回 openid + 昵称，仅内部调用")
    @GetMapping("/{userId}/contact")
    public R<UserContactVO> contact(@PathVariable Long userId) {
        User user = userService.requireActiveUser(userId);
        UserContactVO vo = new UserContactVO();
        vo.setUserId(user.getId());
        vo.setOpenId(user.getOpenId());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        return R.ok(vo);
    }
}
