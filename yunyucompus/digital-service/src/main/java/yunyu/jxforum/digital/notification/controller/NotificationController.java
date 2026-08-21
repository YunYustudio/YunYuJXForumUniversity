package yunyu.jxforum.digital.notification.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.notification.service.NotificationService;
import yunyu.jxforum.digital.notification.vo.NotificationVO;
import yunyu.jxforum.digital.support.auth.CurrentUserId;

/**
 * 站内通知（用户端，小程序）。网关：{@code /wechatapi/notification(s)/**} → {@code /api/notification(s)/**}。
 */
@Tag(name = "P05-通知", description = "未读列表 / 未读计数 / 标记已读")
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @Operation(summary = "通知列表", description = "unread=1 仅未读")
    @GetMapping
    public R<PageResult<NotificationVO>> list(@CurrentUserId Long userId,
                                              @RequestParam(required = false) Integer unread,
                                              @RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        return R.ok(notificationService.list(userId, unread, page, size));
    }

    @Operation(summary = "未读通知数", description = "小红点用：直接读 Redis 计数器，不扫全表；计数缺失自动回退 COUNT 并回填")
    @GetMapping("/unread-count")
    public R<Long> unreadCount(@CurrentUserId Long userId) {
        return R.ok(notificationService.unreadCount(userId));
    }

    @Operation(summary = "标记单条已读")
    @PutMapping("/{id}/read")
    public R<Void> read(@CurrentUserId Long userId, @PathVariable Long id) {
        notificationService.markRead(userId, id);
        return R.ok();
    }

    @Operation(summary = "标记全部已读")
    @PutMapping("/read/all")
    public R<Void> readAll(@CurrentUserId Long userId) {
        notificationService.markAllRead(userId);
        return R.ok();
    }
}
