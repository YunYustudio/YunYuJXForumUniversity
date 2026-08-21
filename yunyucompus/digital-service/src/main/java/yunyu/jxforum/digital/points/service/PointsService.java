package yunyu.jxforum.digital.points.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.points.vo.PointsAccountVO;
import yunyu.jxforum.digital.points.vo.PointsRecordVO;

/**
 * 积分服务。
 * <p>扣减/入账均用乐观锁（version）防并发；每笔变动写 {@code points_record} 流水（balance_after 快照）。
 */
public interface PointsService {

    /** 查询账户（不存在返回零值视图，不落库）。 */
    PointsAccountVO account(Long userId);

    /** 积分明细分页（按时间倒序）。 */
    PageResult<PointsRecordVO> records(Long userId, int page, int size);

    /**
     * 扣减积分。余额不足抛 {@code POINTS_BALANCE_NOT_ENOUGH}，并发冲突抛 {@code POINTS_CONCURRENT_CONFLICT}。
     *
     * @param points  正数，表示扣减量
     */
    void deduct(Long userId, int points, String bizType, String bizId, String description);

    /**
     * 增加积分（签到/发帖奖励/活动奖励等）。
     *
     * @param points 正数，表示增加量
     */
    void earn(Long userId, int points, String bizType, String bizId, String description);

    /**
     * 冻结积分（积分兑换券等占用中）。仅增加 {@code frozen}，余额不变；写一条 freeze 流水。
     *
     * @param points 正数，表示冻结量
     */
    void freeze(Long userId, int points, String bizType, String bizId, String description);

    /**
     * 扣减并释放冻结积分（兑换券确认扣减）。余额与冻结同步减少；写一条 spend 流水。
     *
     * @param points 正数，表示扣减量
     */
    void deductFromFrozen(Long userId, int points, String bizType, String bizId, String description);

    /**
     * 积分过期扫描（定时任务）：把 {@code expiry_time} 已到且未标记过期的入账流水作废，
     * 并按用户汇总从余额中扣除（余额不足只扣到 0，不出现负数）。
     *
     * @param batchSize 单轮处理的流水条数上限
     * @return 本轮标记过期的流水条数，返回 0 表示已扫完
     */
    int expireScan(int batchSize);
}
