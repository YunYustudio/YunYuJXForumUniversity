package yunyu.jxforum.core.content.controller;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.R;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.support.auth.RequirePermission;
import yunyu.jxforum.core.support.client.WxContentSecurityClient;

/** Real UGC moderation smoke tests for administrators. */
@Tag(name = "A09-内容安全测试", description = "调用当前配置的微信文本/图片检测链路")
@RestController
@RequestMapping("/api/admin/content-security/test")
@RequiredArgsConstructor
public class AdminContentSecurityTestController {

    private final WxContentSecurityClient wxContentSecurityClient;

    @Operation(summary = "测试文本检测")
    @RequirePermission("config:view")
    @PostMapping("/text")
    public R<Map<String, Object>> text(@RequestBody TextRequest request) {
        if (request == null || request.content() == null || request.content().isBlank()
                || request.openId() == null || request.openId().isBlank()) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID);
        }
        Instant started = Instant.now();
        WxContentSecurityClient.Suggest suggest = wxContentSecurityClient.checkText(request.content(), request.openId());
        return R.ok(result("text", suggest.name().toLowerCase(), elapsed(started)));
    }

    @Operation(summary = "测试图片检测")
    @RequirePermission("config:view")
    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public R<Map<String, Object>> image(@RequestPart("file") MultipartFile file,
            @RequestParam String openId) {
        if (file == null || file.isEmpty() || openId == null || openId.isBlank()) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID);
        }
        try {
            Instant started = Instant.now();
            wxContentSecurityClient.checkImage(file.getBytes(), file.getContentType(), openId);
            return R.ok(result("image", "pass", elapsed(started)));
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "读取测试图片失败");
        }
    }

    private Map<String, Object> result(String type, String result, long elapsedMs) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("type", type);
        body.put("result", result);
        body.put("elapsedMs", elapsedMs);
        body.put("checkedAt", Instant.now().toString());
        return body;
    }

    private long elapsed(Instant started) {
        return Math.max(0, Duration.between(started, Instant.now()).toMillis());
    }

    private record TextRequest(String content, String openId) {}
}
