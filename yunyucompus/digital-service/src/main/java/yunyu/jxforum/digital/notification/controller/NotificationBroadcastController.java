package yunyu.jxforum.digital.notification.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.notification.service.BroadcastService;
import yunyu.jxforum.digital.notification.vo.BroadcastVO;

/**
 * 平台公告（用户端，小程序）。网关：{@code /wechatapi/notifications/broadcast/**} → {@code /api/notifications/broadcast/**}。
 * <p>schoolId / campusId 由前端传入当前用户所在学校/校区，用于命中定向公告；不传则只看全局公告。
 */
@Tag(name = "P05-通知", description = "平台公告列表")
@RestController
@RequestMapping("/api/notifications/broadcast")
@RequiredArgsConstructor
public class NotificationBroadcastController {

    private final BroadcastService broadcastService;

    @Operation(summary = "可见公告列表", description = "按当前用户学校/校区过滤，仅返回启用且未删除的公告；全局公告所有人可见")
    @GetMapping
    public R<PageResult<BroadcastVO>> list(@RequestParam(required = false) Long schoolId,
                                           @RequestParam(required = false) Long campusId,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return R.ok(broadcastService.visibleList(schoolId, campusId, page, size));
    }
}
