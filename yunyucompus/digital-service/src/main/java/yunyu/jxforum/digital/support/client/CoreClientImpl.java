package yunyu.jxforum.digital.support.client;

import java.time.Duration;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.digital.push.feed.client.CorePostDetail;
import yunyu.jxforum.digital.push.feed.client.CoreSchoolTree;

/**
 * {@link CoreClient} 的 HTTP 实现，目标 {@code {core-base-url}/api/internal/**}，携带 {@code X-Internal-Token}。
 */
@Slf4j
@Component
public class CoreClientImpl implements CoreClient {

    private static final String PENDING_PUSH_PATH = "/api/internal/posts/pending-push";
    private static final String PUSH_DETAIL_PATH = "/api/internal/posts/{postId}/push-detail";
    private static final String POST_DETAIL_PATH = "/api/internal/posts/{postId}/detail";
    private static final String MARK_PUSHED_PATH = "/api/internal/posts/wecom-pushed";
    private static final String USER_CONTACT_PATH = "/api/internal/users/{userId}/contact";
    private static final String SCHOOL_TREE_PATH = "/api/schools/tree";

    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public CoreClientImpl(InternalProperties properties, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        // 严格超时（默认 3000ms）：即使 core-service 卡死也不会无限占用调用方(digital)的连接/线程。
        // 注：远程调用仍应尽量置于 @Transactional 之外，避免长事务持有 DB 连接；此处超时是第一道硬约束。
        Duration timeout = Duration.ofMillis(properties.getTimeoutMillis());
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(properties.getCoreBaseUrl())
                .defaultHeader(CommonConstants.HEADER_INTERNAL_TOKEN, properties.getToken())
                .build();
    }

    @Override
    public List<CorePostView> pendingPushPosts(int limit, Long sinceAt) {
        try {
            Map<?, ?> resp = restClient.get()
                    .uri(uriBuilder -> {
                        var b = uriBuilder.path(PENDING_PUSH_PATH).queryParam("limit", limit);
                        if (sinceAt != null) {
                            b = b.queryParam("sinceAt", sinceAt);
                        }
                        return b.build();
                    })
                    .retrieve()
                    .body(Map.class);
            Object data = unwrap(resp, "拉取待推帖子");
            if (!(data instanceof List<?> list)) {
                return Collections.emptyList();
            }
            return list.stream()
                    .map(item -> objectMapper.convertValue(item, CorePostView.class))
                    .toList();
        } catch (Exception e) {
            log.warn("[CORE] 拉取待推帖子失败（本轮跳过）cause={}", e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public CorePostView postPushDetail(Long postId) {
        try {
            Map<?, ?> resp = restClient.get()
                    .uri(PUSH_DETAIL_PATH, postId)
                    .retrieve()
                    .body(Map.class);
            Object data = unwrap(resp, "查询帖子推送摘要");
            return data == null ? null : objectMapper.convertValue(data, CorePostView.class);
        } catch (Exception e) {
            log.warn("[CORE] 查询帖子推送摘要失败 postId={} cause={}", postId, e.getMessage());
            return null;
        }
    }

    @Override
    public int markPostsPushed(Collection<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return 0;
        }
        try {
            Map<?, ?> resp = restClient.post()
                    .uri(MARK_PUSHED_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("postIds", postIds))
                    .retrieve()
                    .body(Map.class);
            Object data = unwrap(resp, "回写推送标记");
            return data instanceof Number n ? n.intValue() : 0;
        } catch (Exception e) {
            // 回写失败只会导致下一轮重复扫到，去重表兜底不会重复推送
            log.warn("[CORE] 回写推送标记失败 size={} cause={}", postIds.size(), e.getMessage());
            return 0;
        }
    }

    @Override
    public String openIdOf(Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            Map<?, ?> resp = restClient.get()
                    .uri(USER_CONTACT_PATH, userId)
                    .retrieve()
                    .body(Map.class);
            Object data = unwrap(resp, "查询用户 openid");
            if (data instanceof Map<?, ?> m && m.get("openId") != null) {
                return String.valueOf(m.get("openId"));
            }
            return null;
        } catch (Exception e) {
            log.warn("[CORE] 查询用户 openid 失败 userId={} cause={}", userId, e.getMessage());
            return null;
        }
    }

    @Override
    public List<CoreSchoolTree> schoolTree() {
        try {
            Map<?, ?> resp = restClient.get()
                    .uri(SCHOOL_TREE_PATH)
                    .retrieve()
                    .body(Map.class);
            Object data = unwrap(resp, "查询学校树");
            if (!(data instanceof List<?> list)) {
                return Collections.emptyList();
            }
            return list.stream()
                    .map(item -> objectMapper.convertValue(item, CoreSchoolTree.class))
                    .toList();
        } catch (Exception e) {
            log.warn("[CORE] 查询学校树失败（桌面助手绑定群不可用）cause={}", e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public CorePostDetail postDetail(Long postId) {
        if (postId == null) {
            return null;
        }
        try {
            Map<?, ?> resp = restClient.get()
                    .uri(POST_DETAIL_PATH, postId)
                    .retrieve()
                    .body(Map.class);
            Object data = unwrap(resp, "查询帖子详情");
            return data == null ? null : objectMapper.convertValue(data, CorePostDetail.class);
        } catch (Exception e) {
            log.warn("[CORE] 查询帖子详情失败 postId={} cause={}", postId, e.getMessage());
            return null;
        }
    }

    /** 拆 {@code R} 信封；业务码非 SUCCESS 时记日志并返回 null。 */
    private Object unwrap(Map<?, ?> resp, String action) {
        if (resp == null) {
            log.warn("[CORE] {} 无响应", action);
            return null;
        }
        String code = String.valueOf(resp.get("code"));
        if (!ResultCode.SUCCESS.getCode().equals(code)) {
            log.warn("[CORE] {} 返回失败 code={} message={}", action, code, resp.get("message"));
            return null;
        }
        return resp.get("data");
    }
}
