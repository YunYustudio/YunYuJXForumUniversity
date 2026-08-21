package yunyu.jxforum.digital.push.support;

/**
 * 推送域状态常量。
 */
public final class PushConstants {

    private PushConstants() {
    }

    /* ---------- user_subscribe_log.send_status ---------- */

    /** 已授权、尚未消费的发送额度。 */
    public static final String SEND_PENDING = "pending";
    public static final String SEND_SUCCESS = "success";
    public static final String SEND_FAILED = "failed";
    /** 用户拒绝授权，或想发时已无额度。 */
    public static final String SEND_REJECTED = "rejected";

    /* ---------- wecom_push_log.status ---------- */

    public static final String PUSH_SUCCESS = "success";
    public static final String PUSH_FAILED = "failed";
    /** 结果不确定（超时等）：去重时按"已发送"处理，绝不重发。 */
    public static final String PUSH_ERROR = "error";
}
