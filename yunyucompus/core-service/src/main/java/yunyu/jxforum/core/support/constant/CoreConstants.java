package yunyu.jxforum.core.support.constant;

/**
 * core-service 内部业务常量。
 * <p>跨服务共享的常量（请求头、Redis Key 前缀、Pub/Sub 频道）请放 {@code yunyu-common} 的 CommonConstants，
 * 这里只放 core 库枚举值字面量，避免各处硬编码字符串。
 */
public final class CoreConstants {

    private CoreConstants() {
    }

    /* ---------- 用户 status（yunyu_compus_core_user.status） ---------- */
    public static final String USER_STATUS_ACTIVE = "active";
    public static final String USER_STATUS_DISABLED = "disabled";
    public static final String USER_STATUS_BANNED = "banned";

    /* ---------- 用户 role ---------- */
    public static final String USER_ROLE_USER = "user";
    public static final String USER_ROLE_CAMPUS_ADMIN = "campus_admin";

    /* ---------- 来源系统 ---------- */
    public static final String SOURCE_MINIAPP = "miniapp";
    /** 后台手动建档（占位 openId，不参与微信登录）。 */
    public static final String SOURCE_ADMIN = "admin";

    /* ---------- 帖子 status（yunyu_compus_core_post.status） ---------- */
    public static final String POST_STATUS_PUBLISHED = "published";
    public static final String POST_STATUS_PENDING = "pending";
    public static final String POST_STATUS_BLOCKED = "blocked";
    public static final String POST_STATUS_DELETED = "deleted";
    /** 被打回：公开信息流不再展示，但作者本人可见原因并可重新编辑发布（区别于 blocked 违规封禁）。 */
    public static final String POST_STATUS_REJECTED = "rejected";

    /* ---------- 内容安全 audit_status ---------- */
    public static final String AUDIT_PASS = "pass";
    public static final String AUDIT_PENDING = "pending";
    public static final String AUDIT_BLOCKED = "blocked";
    public static final String AUDIT_REVIEW = "review";

    /* ---------- 内容安全动作（FilterEngine 返回） ---------- */
    public static final String FILTER_ACTION_PASS = "pass";
    public static final String FILTER_ACTION_BLOCK = "block";
    public static final String FILTER_ACTION_REPLACE = "replace";
    public static final String FILTER_ACTION_REVIEW = "review";

    /* ---------- 内容过滤规则类型（content_filter_rule.rule_type） ---------- */
    public static final String FILTER_TYPE_KEYWORD = "keyword";
    public static final String FILTER_TYPE_PREFIX = "prefix";
    public static final String FILTER_TYPE_REGEX = "regex";

    /* ---------- 内容过滤适用范围（content_filter_rule.scope） ---------- */
    public static final String FILTER_SCOPE_ALL = "all";
    public static final String FILTER_SCOPE_POST = "post";
    public static final String FILTER_SCOPE_COMMENT = "comment";

    /* ---------- 评论 status（yunyu_compus_core_comment.status） ---------- */
    public static final String COMMENT_STATUS_ACTIVE = "active";
    public static final String COMMENT_STATUS_DELETED = "deleted";

    /* ---------- 举报（yunyu_compus_core_report） ---------- */
    public static final String REPORT_TARGET_POST = "post";
    public static final String REPORT_TARGET_COMMENT = "comment";
    public static final String REPORT_STATUS_PENDING = "pending";
    public static final String REPORT_STATUS_PROCESSING = "processing";
    public static final String REPORT_STATUS_RESOLVED = "resolved";
    public static final String REPORT_STATUS_REJECTED = "rejected";
    /** 举报原因编码白名单（建表注释：spam/porn/illegal/abuse/other）。 */
    public static final java.util.Set<String> REPORT_REASONS =
            java.util.Set.of("spam", "porn", "illegal", "abuse", "other");

    /* ---------- 校区切换 ---------- */
    /** 非首次切换校区消耗积分数（后续可迁移到 sysAll_config）。 */
    public static final int SWITCH_CAMPUS_POINTS_COST = 100;
    public static final String POINTS_BIZ_CAMPUS_SWITCH = "campus_switch";

    /* ---------- Redis 缓存 Key ---------- */
    /** 微信 access_token 缓存。 */
    public static final String CACHE_WX_ACCESS_TOKEN = "wx:access_token";

    /* ---------- Redis 缓存 TTL（秒） ---------- */
    public static final long TTL_SCHOOL_TREE_SECONDS = 3600L;
    public static final long TTL_TRENDING_SECONDS = 30L;
    public static final long TTL_IDEMPOTENT_SECONDS = 300L;
    /** 内容过滤规则内存缓存刷新间隔。 */
    public static final long TTL_FILTER_RULE_SECONDS = 60L;
    /** 信息流分页缓存（只缓存与用户无关的公共部分，个性化字段读后回填）。 */
    public static final long TTL_FEED_SECONDS = 60L;

    /* ---------- 热榜 ---------- */
    /** 自动热榜只展示最近 24 小时发布的帖子。 */
    public static final long TRENDING_WINDOW_MILLIS = 24L * 60 * 60 * 1000;
    /** 热榜最大返回条数。 */
    public static final int TRENDING_MAX_LIMIT = 50;

    /* ---------- 信息流 ---------- */
    /** 只缓存前若干页，深翻页直接查库（缓存命中率低且占内存）。 */
    public static final long FEED_CACHE_MAX_PAGE = 3L;

    /* ---------- 跑腿订单 status（yunyu_compus_core_errand_order.status） ---------- */
    public static final String ERRAND_STATUS_PENDING_PAYMENT = "pending_payment";
    public static final String ERRAND_STATUS_WAITING_RUNNER = "waiting_runner";
    public static final String ERRAND_STATUS_ACCEPTED = "accepted";
    public static final String ERRAND_STATUS_IN_PROGRESS = "in_progress";
    public static final String ERRAND_STATUS_WAITING_CONFIRM = "waiting_confirm";
    public static final String ERRAND_STATUS_TRANSFER_PROCESSING = "transfer_processing";
    public static final String ERRAND_STATUS_COMPLETED = "completed";
    public static final String ERRAND_STATUS_CANCELLED = "cancelled";

    /* ---------- 跑腿支付/转账/退款状态（资金链路，PaymentClient 抽象，mock 模式模拟成功） ---------- */
    public static final String PAYMENT_STATUS_PENDING = "pending";
    public static final String PAYMENT_STATUS_SUCCESS = "success";
    public static final String PAYMENT_STATUS_REFUNDED = "refunded";
    public static final String TRANSFER_STATUS_NONE = "none";
    public static final String REFUND_STATUS_NONE = "none";

    /* ---------- 跑腿资金规则 ---------- */
    /** 默认取消罚金比例（%）：发单人在接单后取消，扣除实付金额的此比例作为跑腿员补偿。 */
    public static final int DEFAULT_CANCEL_PENALTY_PCT = 10;
    /** 支付超时（毫秒）：30 分钟未支付自动取消。 */
    public static final long PAYMENT_TIMEOUT_MILLIS = 30L * 60 * 1000;
    /** 确认超时（毫秒）：48 小时未确认收货，系统自动确认。 */
    public static final long CONFIRM_TIMEOUT_MILLIS = 48L * 60 * 60 * 1000;
    /** 跑腿员同时持有活跃订单上限（accepted/in_progress/waiting_confirm/transfer_processing）。 */
    public static final int RUNNER_MAX_ACTIVE_ORDERS = 1;
    /** 转账重试最大次数。 */
    public static final int TRANSFER_MAX_RETRY = 3;
    /** 退款重试最大次数。 */
    public static final int REFUND_MAX_RETRY = 3;

    /* ---------- 跑腿评价评分范围 ---------- */
    public static final int REVIEW_RATING_MIN = 1;
    public static final int REVIEW_RATING_MAX = 5;

    /* ---------- 跑腿员校园认证状态（yunyu_compus_core_runner_profile.certify_status） ---------- */
    public static final String RUNNER_CERTIFY_NONE = "none";
    public static final String RUNNER_CERTIFY_SUBMITTED = "submitted";
    public static final String RUNNER_CERTIFY_APPROVED = "approved";
    public static final String RUNNER_CERTIFY_REJECTED = "rejected";
    public static final String RUNNER_CERTIFY_DEACTIVATED = "deactivated";

    /* ---------- 跑腿员实名认证状态（yunyu_compus_core_runner_profile.realname_status） ---------- */
    public static final String RUNNER_REALNAME_NONE = "none";
    public static final String RUNNER_REALNAME_SUBMITTED = "submitted";
    public static final String RUNNER_REALNAME_APPROVED = "approved";
    public static final String RUNNER_REALNAME_REJECTED = "rejected";

    /* ---------- 跑腿员实名绑定状态（yunyu_compus_core_runner_identity.status） ---------- */
    public static final String RUNNER_IDENTITY_ACTIVE = "active";
    public static final String RUNNER_IDENTITY_REVOKED = "revoked";

    /* ---------- 实名核验服务商 ---------- */
    public static final String IDENTITY_PROVIDER_MOCK = "mock";
    public static final String IDENTITY_PROVIDER_TENCENT = "tencent_cloud";

    /* ---------- 转账状态（yunyu_compus_core_errand_order.transfer_status） ---------- */
    public static final String TRANSFER_STATUS_ACCEPTED = "ACCEPTED";
    public static final String TRANSFER_STATUS_SUCCESS = "SUCCESS";
    public static final String TRANSFER_STATUS_FAILED = "FAILED";
    public static final String TRANSFER_STATUS_CANCELLED = "CANCELLED";

    /* ---------- 退款状态（yunyu_compus_core_errand_order.refund_status） ---------- */
    public static final String REFUND_STATUS_PENDING = "pending";
    public static final String REFUND_STATUS_SUCCESS = "SUCCESS";
    public static final String REFUND_STATUS_CLOSED = "CLOSED";
    public static final String REFUND_STATUS_ABNORMAL = "ABNORMAL";
}
