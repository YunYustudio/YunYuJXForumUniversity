package yunyu.jxforum.digital.checkin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.checkin.service.CheckinService;
import yunyu.jxforum.digital.checkin.vo.CheckinStatusVO;
import yunyu.jxforum.digital.checkin.vo.UserCheckinVO;
import yunyu.jxforum.digital.support.auth.CurrentUserId;

/**
 * 签到（用户端，小程序）。网关：{@code /wechatapi/checkin/**} → {@code /api/checkin/**}。
 */
@Tag(name = "P03-签到", description = "每日签到 / 签到状态")
@RestController
@RequestMapping("/api/checkin")
@RequiredArgsConstructor
public class CheckinController {

    private final CheckinService checkinService;

    @Operation(summary = "今日签到")
    @PostMapping
    public R<UserCheckinVO> checkin(@CurrentUserId Long userId) {
        return R.ok(checkinService.checkin(userId));
    }

    @Operation(summary = "签到状态（连续天数 + 本月日历）")
    @GetMapping("/status")
    public R<CheckinStatusVO> status(@CurrentUserId Long userId) {
        return R.ok(checkinService.status(userId));
    }
}
