package yunyu.jxforum.digital.activity.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.activity.service.ActivityService;
import yunyu.jxforum.digital.activity.vo.ActivityParticipantVO;
import yunyu.jxforum.digital.activity.vo.ActivityVO;
import yunyu.jxforum.digital.support.auth.CurrentUserId;

/**
 * 活动（用户端，小程序）。网关：{@code /wechatapi/activity/**,/activities} → {@code /api/activity/**,/activities}。
 */
@Tag(name = "P04-活动", description = "活动列表 / 详情 / 报名")
@RestController
@RequestMapping("/api/activities")
@RequiredArgsConstructor
public class ActivityController {

    private final ActivityService activityService;

    @Operation(summary = "活动列表")
    @GetMapping
    public R<PageResult<ActivityVO>> list(@RequestParam(required = false) Long schoolId,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return R.ok(activityService.list(schoolId, status, page, size));
    }

    @Operation(summary = "活动详情")
    @GetMapping("/{id}")
    public R<ActivityVO> detail(@PathVariable Long id) {
        return R.ok(activityService.detail(id));
    }

    @Operation(summary = "我报名的活动")
    @GetMapping("/mine")
    public R<PageResult<ActivityVO>> mine(@CurrentUserId Long userId,
                                          @RequestParam(defaultValue = "1") int page,
                                          @RequestParam(defaultValue = "20") int size) {
        return R.ok(activityService.mine(userId, page, size));
    }

    @Operation(summary = "报名")
    @PostMapping("/{id}/join")
    public R<ActivityParticipantVO> join(@CurrentUserId Long userId, @PathVariable Long id) {
        return R.ok(activityService.join(userId, id));
    }
}
