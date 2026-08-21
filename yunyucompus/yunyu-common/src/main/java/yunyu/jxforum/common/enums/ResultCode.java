package yunyu.jxforum.common.enums;

/**
 * 全局错误码体系。
 * <p>前缀约定（见《ARCHITECTURE.md》8.4 与两份模块设计文档第七/八章）：
 * AUTH_ 认证 / BIZ_ 业务 / TRADE_ 交易 / POINTS_ 积分 / COUPON_ 优惠券 / NOTIFY_ 通知 / COMMON_ 通用。
 */
public enum ResultCode {

    /* ---------- 成功 ---------- */
    SUCCESS("SUCCESS", "操作成功"),

    /* ---------- 通用 COMMON_ ---------- */
    COMMON_PARAM_INVALID("COMMON_PARAM_INVALID", "参数校验失败"),
    COMMON_NOT_FOUND("COMMON_NOT_FOUND", "资源不存在"),
    COMMON_METHOD_NOT_ALLOWED("COMMON_METHOD_NOT_ALLOWED", "请求方法不支持"),
    COMMON_RATE_LIMITED("COMMON_RATE_LIMITED", "请求过于频繁，请稍后再试"),
    COMMON_IDEMPOTENT_REPEAT("COMMON_IDEMPOTENT_REPEAT", "请求重复提交"),
    COMMON_SERVER_ERROR("COMMON_SERVER_ERROR", "服务器开小差了，请稍后重试"),
    COMMON_SERVICE_UNAVAILABLE("COMMON_SERVICE_UNAVAILABLE", "服务暂不可用"),
    COMMON_MAINTENANCE("COMMON_MAINTENANCE", "系统维护中"),
    COMMON_BIZ_NOT_SUPPORTED("COMMON_BIZ_NOT_SUPPORTED", "业务类型不支持"),

    /* ---------- 认证 AUTH_ ---------- */
    AUTH_TOKEN_MISSING("AUTH_TOKEN_MISSING", "未登录"),
    AUTH_TOKEN_INVALID("AUTH_TOKEN_INVALID", "登录凭证无效"),
    AUTH_TOKEN_EXPIRED("AUTH_TOKEN_EXPIRED", "登录已过期，请重新登录"),
    AUTH_FORBIDDEN("AUTH_FORBIDDEN", "无权访问"),
    AUTH_INTERNAL_TOKEN_INVALID("AUTH_INTERNAL_TOKEN_INVALID", "内部接口调用凭证无效"),
    AUTH_ACCOUNT_DISABLED("AUTH_ACCOUNT_DISABLED", "账号已被禁用"),
    AUTH_MUST_CHANGE_PASSWORD("AUTH_MUST_CHANGE_PASSWORD", "请先修改初始密码后再操作"),

    /* ---------- 业务 BIZ_（core-service） ---------- */
    BIZ_USER_NOT_FOUND("BIZ_USER_NOT_FOUND", "用户不存在"),
    BIZ_POST_BLOCKED("BIZ_POST_BLOCKED", "内容涉嫌违规，发布失败"),
    BIZ_POST_NOT_FOUND("BIZ_POST_NOT_FOUND", "帖子不存在或已删除"),
    BIZ_COMMENT_BLOCKED("BIZ_COMMENT_BLOCKED", "内容涉嫌违规，评论失败"),
    BIZ_COMMENT_NOT_FOUND("BIZ_COMMENT_NOT_FOUND", "评论不存在或已删除"),
    BIZ_REPORT_NOT_FOUND("BIZ_REPORT_NOT_FOUND", "举报记录不存在"),
    BIZ_REPORT_DUPLICATED("BIZ_REPORT_DUPLICATED", "你已举报过该内容，请勿重复提交"),
    BIZ_RUNNER_NOT_CERTIFIED("BIZ_RUNNER_NOT_CERTIFIED", "跑腿员认证未通过"),
    BIZ_CAMPUS_NOT_CERTIFIED("BIZ_CAMPUS_NOT_CERTIFIED", "请先完成校园认证"),
    BIZ_CAMPUS_NOT_MATCH("BIZ_CAMPUS_NOT_MATCH", "非本校区订单，无法接单"),
    BIZ_REVIEW_NOT_FOUND("BIZ_REVIEW_NOT_FOUND", "评价不存在"),
    BIZ_REVIEW_DUPLICATED("BIZ_REVIEW_DUPLICATED", "每笔订单只能评价一次"),
    BIZ_RUNNER_ALREADY_APPLIED("BIZ_RUNNER_ALREADY_APPLIED", "已提交认证申请，请勿重复提交"),
    BIZ_REALNAME_ALREADY_VERIFIED("BIZ_REALNAME_ALREADY_VERIFIED", "已完成实名认证，无需重复提交"),
    BIZ_IDENTITY_ALREADY_BOUND("BIZ_IDENTITY_ALREADY_BOUND", "该身份证已被其他账号绑定"),
    BIZ_REALNAME_VERIFY_FAILED("BIZ_REALNAME_VERIFY_FAILED", "实名核验失败，请检查信息是否正确"),
    BIZ_RUNNER_NOT_REALNAMED("BIZ_RUNNER_NOT_REALNAMED", "请先完成实名认证"),
    BIZ_FILE_TOO_LARGE("BIZ_FILE_TOO_LARGE", "文件大小超过限制"),
    BIZ_FILE_TYPE_NOT_ALLOWED("BIZ_FILE_TYPE_NOT_ALLOWED", "不支持的文件类型"),
    BIZ_FILE_UPLOAD_FAILED("BIZ_FILE_UPLOAD_FAILED", "文件上传失败"),
    BIZ_IMAGE_BLOCKED("BIZ_IMAGE_BLOCKED", "图片涉嫌违规，上传失败"),

    /* ---------- 交易 TRADE_（core-service） ---------- */
    TRADE_ORDER_NOT_FOUND("TRADE_ORDER_NOT_FOUND", "订单不存在"),
    TRADE_ORDER_STATUS_INVALID("TRADE_ORDER_STATUS_INVALID", "订单状态不允许该操作"),
    TRADE_PAY_REPEATED("TRADE_PAY_REPEATED", "订单已支付，请勿重复支付"),
    TRADE_PAY_FAILED("TRADE_PAY_FAILED", "支付失败"),
    TRADE_REFUND_FAILED("TRADE_REFUND_FAILED", "退款失败"),
    TRADE_TRANSFER_FAILED("TRADE_TRANSFER_FAILED", "转账失败"),
    TRADE_ORDER_LOCKED("TRADE_ORDER_LOCKED", "订单正在处理中，请稍后重试"),

    /* ---------- 积分 POINTS_（digital-service） ---------- */
    POINTS_ACCOUNT_NOT_FOUND("POINTS_ACCOUNT_NOT_FOUND", "积分账户不存在"),
    POINTS_BALANCE_NOT_ENOUGH("POINTS_BALANCE_NOT_ENOUGH", "积分余额不足"),
    POINTS_CONCURRENT_CONFLICT("POINTS_CONCURRENT_CONFLICT", "积分变动冲突，请重试"),

    /* ---------- 优惠券 COUPON_（digital-service） ---------- */
    COUPON_NOT_FOUND("COUPON_NOT_FOUND", "优惠券不存在"),
    COUPON_ALREADY_CLAIMED("COUPON_ALREADY_CLAIMED", "已领取过该优惠券"),
    COUPON_SOLD_OUT("COUPON_SOLD_OUT", "优惠券已被领完"),
    COUPON_NOT_AVAILABLE("COUPON_NOT_AVAILABLE", "优惠券不可用"),

    /* ---------- 通知 NOTIFY_（digital-service） ---------- */
    NOTIFY_SUBSCRIBE_DENIED("NOTIFY_SUBSCRIBE_DENIED", "用户未授权订阅消息"),
    NOTIFY_PUSH_FAILED("NOTIFY_PUSH_FAILED", "消息推送失败");

    private final String code;
    private final String message;

    ResultCode(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
