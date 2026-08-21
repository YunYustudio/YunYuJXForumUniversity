package yunyu.jxforum.digital.push.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.digital.admin.log.OperationLog;
import yunyu.jxforum.digital.push.dto.SubscribeTemplateSaveRequest;
import yunyu.jxforum.digital.push.dto.WecomGroupBindingSaveRequest;
import yunyu.jxforum.digital.push.dto.WecomPushRequest;
import yunyu.jxforum.digital.push.service.SubscribeService;
import yunyu.jxforum.digital.push.service.WecomPushService;
import yunyu.jxforum.digital.push.vo.SubscribeTemplateVO;
import yunyu.jxforum.digital.push.vo.UserSubscribeLogVO;
import yunyu.jxforum.digital.push.vo.WecomGroupBindingVO;
import yunyu.jxforum.digital.push.vo.WecomPushLogVO;
import yunyu.jxforum.digital.support.auth.RequirePermission;

/**
 * 推送运营管理。网关：{@code /adminapi/push/**} → {@code /api/admin/push/**}。
 * <p>覆盖：订阅模板 CRUD、订阅流水查询、企微群绑定 CRUD、推送流水查询、手动补推。
 */
@Tag(name = "A09-推送管理", description = "订阅模板 / 企微群绑定 / 推送流水")
@RestController
@RequestMapping("/api/admin/push")
@Validated
@RequiredArgsConstructor
public class AdminPushController {

    private final SubscribeService subscribeService;
    private final WecomPushService wecomPushService;

    /* ---------- 订阅模板 ---------- */

    @Operation(summary = "订阅模板分页")
    @RequirePermission("push:list")
    @GetMapping("/templates")
    public R<PageResult<SubscribeTemplateVO>> templates(@RequestParam(defaultValue = "1") @Min(1) int page,
                                                        @RequestParam(defaultValue = "20") @Min(1) int size) {
        return R.ok(subscribeService.adminPageTemplates(page, size));
    }

    @Operation(summary = "新建订阅模板")
    @OperationLog(module = "push", action = "create", value = "新建订阅模板")
    @RequirePermission("push:send")
    @PostMapping("/templates")
    public R<SubscribeTemplateVO> createTemplate(@Valid @RequestBody SubscribeTemplateSaveRequest request) {
        return R.ok(subscribeService.createTemplate(request));
    }

    @Operation(summary = "编辑订阅模板")
    @OperationLog(module = "push", action = "update", value = "编辑订阅模板")
    @RequirePermission("push:send")
    @PutMapping("/templates/{id}")
    public R<SubscribeTemplateVO> updateTemplate(@PathVariable Long id,
                                                 @Valid @RequestBody SubscribeTemplateSaveRequest request) {
        return R.ok(subscribeService.updateTemplate(id, request));
    }

    @Operation(summary = "删除订阅模板（软删）")
    @OperationLog(module = "push", action = "delete", value = "删除订阅模板")
    @RequirePermission("push:send")
    @DeleteMapping("/templates/{id}")
    public R<Void> removeTemplate(@PathVariable Long id) {
        subscribeService.removeTemplate(id);
        return R.ok();
    }

    @Operation(summary = "订阅流水分页", description = "可按用户 / 类型 / 状态过滤，排查漏发")
    @RequirePermission("push:list")
    @GetMapping("/subscribe-logs")
    public R<PageResult<UserSubscribeLogVO>> subscribeLogs(@RequestParam(required = false) Long userId,
                                                           @RequestParam(required = false) String subType,
                                                           @RequestParam(required = false) String sendStatus,
                                                           @RequestParam(defaultValue = "1") @Min(1) int page,
                                                           @RequestParam(defaultValue = "20") @Min(1) int size) {
        return R.ok(subscribeService.adminPageLogs(userId, subType, sendStatus, page, size));
    }

    /* ---------- 企微群绑定 ---------- */

    @Operation(summary = "群绑定分页")
    @RequirePermission("push:list")
    @GetMapping("/bindings")
    public R<PageResult<WecomGroupBindingVO>> bindings(@RequestParam(required = false) String chatId,
                                                       @RequestParam(required = false) Long schoolId,
                                                       @RequestParam(defaultValue = "1") @Min(1) int page,
                                                       @RequestParam(defaultValue = "20") @Min(1) int size) {
        return R.ok(wecomPushService.adminPageBindings(chatId, schoolId, page, size));
    }

    @Operation(summary = "新增群绑定", description = "不传 pushFromAt 则以当前时间为水位线")
    @OperationLog(module = "push", action = "create", value = "新增企微群绑定")
    @RequirePermission("push:send")
    @PostMapping("/bindings")
    public R<WecomGroupBindingVO> createBinding(@Valid @RequestBody WecomGroupBindingSaveRequest request) {
        return R.ok(wecomPushService.createBinding(request));
    }

    @Operation(summary = "编辑群绑定")
    @OperationLog(module = "push", action = "update", value = "编辑企微群绑定")
    @RequirePermission("push:send")
    @PutMapping("/bindings/{id}")
    public R<WecomGroupBindingVO> updateBinding(@PathVariable Long id,
                                                @Valid @RequestBody WecomGroupBindingSaveRequest request) {
        return R.ok(wecomPushService.updateBinding(id, request));
    }

    @Operation(summary = "删除群绑定（软删）")
    @OperationLog(module = "push", action = "delete", value = "删除企微群绑定")
    @RequirePermission("push:send")
    @DeleteMapping("/bindings/{id}")
    public R<Void> removeBinding(@PathVariable Long id) {
        wecomPushService.removeBinding(id);
        return R.ok();
    }

    /* ---------- 推送流水 / 补推 ---------- */

    @Operation(summary = "推送流水分页")
    @RequirePermission("push:list")
    @GetMapping("/logs")
    public R<PageResult<WecomPushLogVO>> logs(@RequestParam(required = false) Long postId,
                                              @RequestParam(required = false) String status,
                                              @RequestParam(defaultValue = "1") @Min(1) int page,
                                              @RequestParam(defaultValue = "20") @Min(1) int size) {
        return R.ok(wecomPushService.adminPageLogs(postId, status, page, size));
    }

    @Operation(summary = "手动补推", description = "force=true 会忽略去重强制重发，谨慎使用")
    @OperationLog(module = "push", action = "push", value = "手动补推帖子")
    @RequirePermission("push:send")
    @PostMapping("/retry")
    public R<Integer> retry(@Valid @RequestBody WecomPushRequest request) {
        return R.ok(wecomPushService.push(request));
    }
}
