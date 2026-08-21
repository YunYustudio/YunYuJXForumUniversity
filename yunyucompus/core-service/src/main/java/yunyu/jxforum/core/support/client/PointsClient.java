package yunyu.jxforum.core.support.client;

/**
 * digital-service 积分账户内部客户端（core 唯一的跨服务同步写）。
 * <p>调用失败会抛 {@code BizException}，由调用方所在事务回滚（如切换校区扣积分失败则不改校区）。
 */
public interface PointsClient {

    /**
     * 扣减积分。
     *
     * @param userId  用户
     * @param points  扣减数量（正整数）
     * @param bizType 业务类型，如 {@code campus_switch}
     * @param bizId   业务单据号，用于 digital 侧幂等
     */
    void deduct(Long userId, int points, String bizType, String bizId);
}
