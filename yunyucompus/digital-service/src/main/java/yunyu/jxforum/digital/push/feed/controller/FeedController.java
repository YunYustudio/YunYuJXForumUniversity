package yunyu.jxforum.digital.push.feed.controller;

import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import yunyu.jxforum.common.api.R;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.digital.push.client.PushProperties;
import yunyu.jxforum.digital.push.feed.dto.FeedGroupSyncReq;
import yunyu.jxforum.digital.push.feed.dto.FeedPushLogReq;
import yunyu.jxforum.digital.push.feed.service.FeedService;
import yunyu.jxforum.digital.push.feed.vo.FeedCustomGroupsVO;
import yunyu.jxforum.digital.push.feed.vo.FeedPostDetail;
import yunyu.jxforum.digital.push.feed.vo.FeedPostVO;
import yunyu.jxforum.digital.push.feed.vo.FeedPushedGroupsVO;
import yunyu.jxforum.digital.push.feed.vo.FeedSchoolListVO;
import yunyu.jxforum.digital.push.feed.vo.FeedSyncResultVO;

/**
 * 桌面推送助手（Python 端）后端协调接口。
 * <p>网关映射（与小程序端前缀隔离，避免误伤）：{@code /wechatapi/feed/**}、{@code /wechatapi/posts/**}、
 * {@code /wechatapi/schools/list} → 本控制器 {@code /api/feed/**}、{@code /api/posts/**}、{@code /api/schools/list}。
 * <p>鉴权：受 {@code yunyu.push.pusher-token} 保护（dev 下留空则不校验）。桌面助手通过
 * {@code X-Pusher-Token} 请求头携带，缺失或不符返回 403。
 */
@Tag(name = "F01-桌面推送助手", description = "学校树 / 帖子拉取 / 群绑定同步 / 推送流水回写")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FeedController {

    private final FeedService feedService;
    private final PushProperties pushProperties;

    private void assertToken(String token) {
        String expected = pushProperties.getPusherToken();
        if (expected != null && !expected.isBlank() && !expected.equals(token)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN, "推送助手令牌校验失败");
        }
    }

    @Operation(summary = "学校/校区树", description = "桌面助手绑定群下拉用")
    @GetMapping({"/schools/list", "/pusher/schools/list"})
    public R<FeedSchoolListVO> schools(@RequestHeader(value = "X-Pusher-Token", required = false) String token) {
        assertToken(token);
        return R.ok(feedService.schoolList());
    }

    @Operation(summary = "帖子完整详情", description = "桌面助手「已推送」页用")
    @GetMapping("/posts/{id}")
    public R<FeedPostDetail> postDetail(@PathVariable("id") Long id,
                                        @RequestHeader(value = "X-Pusher-Token", required = false) String token) {
        assertToken(token);
        return R.ok(feedService.postDetail(id));
    }

    @Operation(summary = "自定义群绑定", description = "includeEmpty=false 时附待推总数")
    @GetMapping("/feed/customGroups")
    public R<FeedCustomGroupsVO> customGroups(@RequestParam(defaultValue = "true") boolean includeEmpty,
                                               @RequestParam(defaultValue = "false") boolean metadataOnly,
                                               @RequestHeader(value = "X-Pusher-Token", required = false) String token) {
        assertToken(token);
        return R.ok(feedService.customGroups(includeEmpty));
    }

    @Operation(summary = "群绑定水位线同步", description = "upsert，返回 synced/skipped")
    @PostMapping("/feed/groupBindings/sync")
    public R<FeedSyncResultVO> sync(@RequestBody List<FeedGroupSyncReq> groups,
                                    @RequestHeader(value = "X-Pusher-Token", required = false) String token) {
        assertToken(token);
        return R.ok(feedService.syncBindings(groups));
    }

    @Operation(summary = "未推送最新帖", description = "wecom_pushed=0 且已发布审核通过")
    @GetMapping("/feed/latest")
    public R<Map<String, Object>> latest(@RequestParam(required = false) Integer limit,
                                         @RequestParam(required = false) String scope,
                                         @RequestHeader(value = "X-Pusher-Token", required = false) String token) {
        assertToken(token);
        List<FeedPostVO> posts = feedService.latest(limit == null ? 20 : limit, scope);
        return R.ok(Map.of("posts", posts));
    }

    @Operation(summary = "某群待推帖", description = "按群绑定学校/校区 + 水位线 + 去重过滤")
    @GetMapping("/feed/latestForChat")
    public R<Map<String, Object>> latestForChat(@RequestParam String chatId,
                                                 @RequestParam(required = false) String channel,
                                                 @RequestParam(required = false) Long schoolId,
                                                 @RequestParam(required = false) Long campusId,
                                                 @RequestParam(required = false) Integer limit,
                                                 @RequestHeader(value = "X-Pusher-Token", required = false) String token) {
        assertToken(token);
        List<FeedPostVO> posts = feedService.latestForChat(chatId, channel, schoolId, campusId,
                limit == null ? 20 : limit);
        return R.ok(Map.of("posts", posts));
    }

    @Operation(summary = "已推送帖", description = "流水 success/error 去重后的帖子")
    @GetMapping("/feed/pushed")
    public R<Map<String, Object>> pushed(@RequestParam(required = false) Integer limit,
                                         @RequestHeader(value = "X-Pusher-Token", required = false) String token) {
        assertToken(token);
        List<FeedPostVO> posts = feedService.pushed(limit == null ? 20 : limit);
        return R.ok(Map.of("posts", posts));
    }

    @Operation(summary = "帖子已推送群组", description = "postIds → 已推送群 chatId 列表")
    @PostMapping("/feed/pushedGroups")
    public R<FeedPushedGroupsVO> pushedGroups(@RequestBody Map<String, Object> body,
                                              @RequestHeader(value = "X-Pusher-Token", required = false) String token) {
        assertToken(token);
        List<Long> postIds = body == null ? null : castPostIds(body.get("postIds"));
        String channel = body == null ? null : (String) body.get("channel");
        return R.ok(feedService.pushedGroups(postIds, channel));
    }

    @Operation(summary = "回写推送流水", description = "单条 success/failed/error")
    @PostMapping("/feed/pushLog")
    public R<Map<String, Object>> pushLog(@RequestBody FeedPushLogReq req,
                                          @RequestHeader(value = "X-Pusher-Token", required = false) String token) {
        assertToken(token);
        boolean recorded = feedService.recordPushLog(req);
        return R.ok(Map.of("recorded", recorded));
    }

    @Operation(summary = "标记已推送", description = "幂等，返回受影响行数")
    @PostMapping("/feed/markPushed")
    public R<Map<String, Object>> markPushed(@RequestBody Map<String, Object> body,
                                             @RequestHeader(value = "X-Pusher-Token", required = false) String token) {
        assertToken(token);
        List<Long> postIds = body == null ? null : castPostIds(body.get("postIds"));
        int updated = feedService.markPushed(postIds);
        return R.ok(Map.of("updated", updated));
    }

    @SuppressWarnings("unchecked")
    private List<Long> castPostIds(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof List<?> list) {
            return list.stream()
                    .filter(java.util.Objects::nonNull)
                    .map(o -> o instanceof Number n ? n.longValue() : null)
                    .filter(java.util.Objects::nonNull)
                    .toList();
        }
        return null;
    }
}
