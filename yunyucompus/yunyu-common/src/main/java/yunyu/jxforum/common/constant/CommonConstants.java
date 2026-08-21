package yunyu.jxforum.common.constant;

import java.util.List;

/**
 * 全局常量（跨服务共享的约定：请求头、Redis Key 前缀、事件频道）。
 */
public final class CommonConstants {

    private CommonConstants() {
    }

    /* ---------- 请求头 ---------- */
    public static final String TRACE_ID = "traceId";
    public static final String HEADER_TRACE_ID = "X-Trace-Id";
    public static final String HEADER_AUTHORIZATION = "Authorization";
    public static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";
    public static final String HEADER_INTERNAL_TOKEN = "X-Internal-Token";
    /** 网关鉴权后回写的用户标识，业务服务信任该头（业务端口不对公网暴露）。 */
    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String BEARER_PREFIX = "Bearer ";

    /* ---------- 路由前缀（网关静态路由） ---------- */
    public static final String PATH_MINIAPP = "/wechatapi";
    public static final String PATH_ADMIN = "/adminapi";
    public static final String PATH_INTERNAL = "/api/internal";

    /* ---------- Redis Key（《ARCHITECTURE.md》7.3） ---------- */
    public static final String CACHE_FEED = "feed:";
    public static final String CACHE_USER = "user:";
    public static final String CACHE_SESSION = "session:";
    public static final String CACHE_SYS_CONFIG = "config:sysAll";
    public static final String CACHE_SCHOOL_TREE = "school:tree";
    public static final String CACHE_TRENDING = "trending:";
    public static final String LOCK_PREFIX = "lock:";
    public static final String RATE_PREFIX = "rate:";
    public static final String IDEM_PREFIX = "idem:";
    /** 未读通知计数：{@code notify:unread:{userId}}（《通知系统改造方案》§4.3）。 */
    public static final String CACHE_NOTIFY_UNREAD = "notify:unread:";

    /* ---------- Redis Streams 事件频道（core → digital） ---------- */
    public static final String EVENT_POST_PUBLISHED = "post.published";
    public static final String EVENT_POST_LIKED = "post.liked";
    public static final String EVENT_COMMENT_CREATED = "comment.created";
    public static final String EVENT_CAMPUS_SWITCHED = "campus.switched";
    /** 举报处理完成：digital 侧据此给举报人发通知（notification.related_report_id）。 */
    public static final String EVENT_REPORT_HANDLED = "report.handled";
    public static final String EVENT_ERRAND_ORDER_CREATED = "errand.order.created";
    public static final String EVENT_ERRAND_ORDER_ACCEPTED = "errand.order.accepted";
    public static final String EVENT_ERRAND_ORDER_COMPLETED = "errand.order.completed";
    public static final String EVENT_CONFIG_CHANGED = "config.changed";
    /** 新用户注册（注册即登录）：digital 发欢迎通知。 */
    public static final String EVENT_USER_REGISTERED = "user.registered";
    /** 管理员人工处置帖子（下架/删除）：通知作者，带管理员名与原因。 */
    public static final String EVENT_POST_MODERATED = "post.moderated";
    /** 论坛管理员打回帖子：通知作者，带原因。 */
    public static final String EVENT_POST_REJECTED = "post.rejected";
    /** 平台撤回（机审/AI 判违规自动下架）：通知作者，平台身份。 */
    public static final String EVENT_POST_RECALLED = "post.recalled";
    /** 评论被管理员删除：通知评论作者。 */
    public static final String EVENT_COMMENT_DELETED = "comment.deleted";

    /* ---------- Redis Streams（《通知系统改造方案》§4.1） ---------- */
    /** Stream key 前缀，最终 key 形如 {@code stream:post.liked}。 */
    public static final String STREAM_PREFIX = "stream:";
    /** digital 侧消费组名。 */
    public static final String STREAM_GROUP_DIGITAL = "digital-cg";
    /** Stream 记录中承载事件 JSON 的字段名（发布端写入、消费端读取，必须一致）。 */
    public static final String STREAM_FIELD_PAYLOAD = "payload";
    /** 每个 Stream 保留的最大消息条数（近似裁剪，防止内存无界增长）。 */
    public static final long STREAM_MAX_LEN = 10_000L;

    /**
     * 全量事件频道（发布端与消费端共用，新增事件只需在此登记一次）。
     */
    public static final List<String> EVENT_CHANNELS = List.of(
            EVENT_POST_PUBLISHED,
            EVENT_POST_LIKED,
            EVENT_COMMENT_CREATED,
            EVENT_CAMPUS_SWITCHED,
            EVENT_REPORT_HANDLED,
            EVENT_CONFIG_CHANGED,
            EVENT_ERRAND_ORDER_CREATED,
            EVENT_ERRAND_ORDER_ACCEPTED,
            EVENT_ERRAND_ORDER_COMPLETED,
            EVENT_USER_REGISTERED,
            EVENT_POST_MODERATED,
            EVENT_POST_REJECTED,
            EVENT_POST_RECALLED,
            EVENT_COMMENT_DELETED);

    /** 频道 → Stream key（{@code post.liked} → {@code stream:post.liked}）。 */
    public static String streamKey(String channel) {
        return STREAM_PREFIX + channel;
    }

    /** Stream key → 频道（消费端从 record.getStream() 反解事件名）。 */
    public static String channelOf(String streamKey) {
        return streamKey != null && streamKey.startsWith(STREAM_PREFIX)
                ? streamKey.substring(STREAM_PREFIX.length())
                : streamKey;
    }

    /* ---------- 逻辑删除 ---------- */
    public static final long NOT_DELETED = 0L;
}
