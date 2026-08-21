package yunyu.jxforum.digital.coupon.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.coupon.dto.CouponTemplateCreateRequest;
import yunyu.jxforum.digital.coupon.dto.CouponTemplateUpdateRequest;
import yunyu.jxforum.digital.coupon.vo.CouponTemplateVO;
import yunyu.jxforum.digital.coupon.vo.UserCouponVO;

/**
 * 优惠券服务。
 * <p>领券原子自增防超发；核销置 used；积分兑换走 {@code PointsService} 冻结→扣减，事务回滚。
 */
public interface CouponService {

    /** 可领取模板列表（用户端，status=active 且有效期内）。 */
    PageResult<CouponTemplateVO> templates(int page, int size);

    /** 用户领券（校验限领 / 库存 / 时间窗）。 */
    UserCouponVO claim(Long userId, Long templateId);

    /** 我的优惠券。 */
    PageResult<UserCouponVO> myCoupons(Long userId, String status, int page, int size);

    /** 核销（内部，core → digital，跑腿置顶付费等）。 */
    void consume(Long userCouponId, Long orderId);

    /** 积分兑换券：冻结积分 → 发券 → 扣减，事务回滚。 */
    UserCouponVO exchange(Long userId, Long templateId);

    /**
     * 过期扫描（定时任务入口）：{@code status=available AND expired_at < now} → 置 {@code expired}。
     *
     * @param batchSize 单轮上限，&lt;=0 用默认值
     * @return 本轮置为过期的券数，返回 0 表示已扫干净
     */
    int expireScan(int batchSize);

    /* ---------- 管理后台 ---------- */

    PageResult<CouponTemplateVO> adminPage(int page, int size);

    CouponTemplateVO create(CouponTemplateCreateRequest request);

    CouponTemplateVO update(Long id, CouponTemplateUpdateRequest request);

    void remove(Long id);
}
