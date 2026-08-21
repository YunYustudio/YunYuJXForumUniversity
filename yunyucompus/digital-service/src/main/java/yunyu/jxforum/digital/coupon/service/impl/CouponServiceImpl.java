package yunyu.jxforum.digital.coupon.service.impl;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.digital.coupon.dto.CouponTemplateCreateRequest;
import yunyu.jxforum.digital.coupon.dto.CouponTemplateUpdateRequest;
import yunyu.jxforum.digital.coupon.entity.CouponTemplate;
import yunyu.jxforum.digital.coupon.entity.UserCoupon;
import yunyu.jxforum.digital.coupon.mapper.CouponTemplateMapper;
import yunyu.jxforum.digital.coupon.mapper.UserCouponMapper;
import yunyu.jxforum.digital.coupon.service.CouponService;
import yunyu.jxforum.digital.coupon.vo.CouponTemplateVO;
import yunyu.jxforum.digital.coupon.vo.UserCouponVO;
import yunyu.jxforum.digital.points.service.PointsService;

/**
 * 优惠券服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CouponServiceImpl implements CouponService {

    /** 用户券状态：可用。 */
    private static final String COUPON_STATUS_AVAILABLE = "available";
    /** 用户券状态：已核销。 */
    private static final String COUPON_STATUS_USED = "used";
    /** 用户券状态：已过期。 */
    private static final String COUPON_STATUS_EXPIRED = "expired";

    /** 过期扫描默认批量。 */
    private static final int DEFAULT_EXPIRE_BATCH = 500;
    /** 过期扫描批量硬上限，防止一次 UPDATE 锁太多行。 */
    private static final int MAX_EXPIRE_BATCH = 2000;

    private final CouponTemplateMapper templateMapper;
    private final UserCouponMapper userCouponMapper;
    private final PointsService pointsService;

    @Override
    public PageResult<CouponTemplateVO> templates(int page, int size) {
        long now = Instant.now().toEpochMilli();
        Page<CouponTemplate> p = templateMapper.selectPage(Page.of(page, size),
                Wrappers.<CouponTemplate>lambdaQuery()
                        .eq(CouponTemplate::getStatus, "active")
                        .and(w -> w.isNull(CouponTemplate::getEndTime)
                                .or().gt(CouponTemplate::getEndTime, now))
                        .orderByDesc(CouponTemplate::getCreatedAt));
        return PageResult.of(p.getRecords().stream().map(CouponTemplateVO::of).toList(),
                p.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserCouponVO claim(Long userId, Long templateId) {
        CouponTemplate t = templateMapper.selectById(templateId);
        if (t == null) {
            throw BizException.of(ResultCode.COUPON_NOT_FOUND);
        }
        long now = Instant.now().toEpochMilli();
        if (!"active".equals(t.getStatus())) {
            throw BizException.of(ResultCode.COUPON_NOT_AVAILABLE);
        }
        if (t.getStartTime() != null && t.getStartTime() > now) {
            throw BizException.of(ResultCode.COUPON_NOT_AVAILABLE);
        }
        if (t.getEndTime() != null && t.getEndTime() < now) {
            throw BizException.of(ResultCode.COUPON_NOT_AVAILABLE);
        }
        if (t.getPerUserLimit() != null && t.getPerUserLimit() > 0) {
            long owned = userCouponMapper.selectCount(Wrappers.<UserCoupon>lambdaQuery()
                    .eq(UserCoupon::getUserId, userId)
                    .eq(UserCoupon::getTemplateId, templateId));
            if (owned >= t.getPerUserLimit()) {
                throw BizException.of(ResultCode.COUPON_ALREADY_CLAIMED);
            }
        }
        // 原子自增 claimed_count，防并发超领
        // 限量券（total_count>0）：claimed_count < total_count 才允许领
        // 无限券（total_count=0）：不校验库存
        int rows = templateMapper.update(null, Wrappers.<CouponTemplate>lambdaUpdate()
                .eq(CouponTemplate::getId, t.getId())
                .and(w -> w.eq(CouponTemplate::getTotalCount, 0)
                        .or().apply("claimed_count < total_count"))
                .setSql("claimed_count = claimed_count + 1"));
        if (rows == 0) {
            throw BizException.of(ResultCode.COUPON_SOLD_OUT);
        }
        UserCoupon coupon = new UserCoupon();
        coupon.setUserId(userId);
        coupon.setTemplateId(templateId);
        coupon.setStatus(COUPON_STATUS_AVAILABLE);
        coupon.setReceivedAt(now);
        coupon.setExpiredAt(t.getEndTime());
        coupon.setCreatedAt(now);
        coupon.setUpdatedAt(now);
        userCouponMapper.insert(coupon);
        log.info("[COUPON] 用户领券 userId={} templateId={} couponId={}", userId, templateId, coupon.getId());
        return toVoWithTemplate(coupon);
    }

    @Override
    public PageResult<UserCouponVO> myCoupons(Long userId, String status, int page, int size) {
        Page<UserCoupon> p = userCouponMapper.selectPage(Page.of(page, size),
                Wrappers.<UserCoupon>lambdaQuery()
                        .eq(UserCoupon::getUserId, userId)
                        .eq(status != null && !status.isBlank(), UserCoupon::getStatus, status)
                        .orderByDesc(UserCoupon::getCreatedAt));
        return PageResult.of(p.getRecords().stream().map(this::toVoWithTemplate).toList(),
                p.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void consume(Long userCouponId, Long orderId) {
        UserCoupon coupon = userCouponMapper.selectById(userCouponId);
        if (coupon == null || !COUPON_STATUS_AVAILABLE.equals(coupon.getStatus())) {
            throw BizException.of(ResultCode.COUPON_NOT_AVAILABLE);
        }
        // 核销时校验有效期，不依赖过期 Job 兜底（Job 有最长 1 小时窗口）
        long now = Instant.now().toEpochMilli();
        if (coupon.getExpiredAt() != null && coupon.getExpiredAt() < now) {
            // 标记过期
            UserCoupon exp = new UserCoupon();
            exp.setId(userCouponId);
            exp.setStatus(COUPON_STATUS_EXPIRED);
            exp.setUpdatedAt(now);
            userCouponMapper.updateById(exp);
            throw BizException.of(ResultCode.COUPON_NOT_AVAILABLE);
        }
        int rows = userCouponMapper.update(null, Wrappers.<UserCoupon>lambdaUpdate()
                .eq(UserCoupon::getId, userCouponId)
                .eq(UserCoupon::getStatus, COUPON_STATUS_AVAILABLE)
                .set(UserCoupon::getStatus, COUPON_STATUS_USED)
                .set(UserCoupon::getOrderId, orderId)
                .set(UserCoupon::getUsedAt, now)
                .set(UserCoupon::getUpdatedAt, now));
        if (rows == 0) {
            throw BizException.of(ResultCode.COUPON_NOT_AVAILABLE);
        }
        // used_count 原子自增
        templateMapper.update(null, Wrappers.<CouponTemplate>lambdaUpdate()
                .eq(CouponTemplate::getId, coupon.getTemplateId())
                .setSql("used_count = used_count + 1"));
        log.info("[COUPON] 核销 userCouponId={} orderId={}", userCouponId, orderId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserCouponVO exchange(Long userId, Long templateId) {
        CouponTemplate t = templateMapper.selectById(templateId);
        if (t == null) {
            throw BizException.of(ResultCode.COUPON_NOT_FOUND);
        }
        // 复用 claim 的守卫：状态/时间窗/每人限领
        long now = Instant.now().toEpochMilli();
        if (!"active".equals(t.getStatus())) {
            throw BizException.of(ResultCode.COUPON_NOT_AVAILABLE);
        }
        if (t.getStartTime() != null && t.getStartTime() > now) {
            throw BizException.of(ResultCode.COUPON_NOT_AVAILABLE);
        }
        if (t.getEndTime() != null && t.getEndTime() < now) {
            throw BizException.of(ResultCode.COUPON_NOT_AVAILABLE);
        }
        if (t.getPerUserLimit() != null && t.getPerUserLimit() > 0) {
            long owned = userCouponMapper.selectCount(Wrappers.<UserCoupon>lambdaQuery()
                    .eq(UserCoupon::getUserId, userId)
                    .eq(UserCoupon::getTemplateId, templateId));
            if (owned >= t.getPerUserLimit()) {
                throw BizException.of(ResultCode.COUPON_ALREADY_CLAIMED);
            }
        }
        int need = t.getPointsRequired() == null ? 0 : t.getPointsRequired();
        if (need <= 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "该券不支持积分兑换");
        }
        int balance = pointsService.account(userId).getBalance();
        if (balance < need) {
            throw BizException.of(ResultCode.POINTS_BALANCE_NOT_ENOUGH);
        }
        // 原子自增 claimed_count，防并发超领（与 claim 相同逻辑）
        int rows = templateMapper.update(null, Wrappers.<CouponTemplate>lambdaUpdate()
                .eq(CouponTemplate::getId, t.getId())
                .and(w -> w.eq(CouponTemplate::getTotalCount, 0)
                        .or().apply("claimed_count < total_count"))
                .setSql("claimed_count = claimed_count + 1"));
        if (rows == 0) {
            throw BizException.of(ResultCode.COUPON_SOLD_OUT);
        }
        // 1) 冻结积分
        pointsService.freeze(userId, need, "exchange_coupon", "tpl:" + templateId, "兑换优惠券冻结");
        // 2) 发券
        UserCoupon coupon = new UserCoupon();
        coupon.setUserId(userId);
        coupon.setTemplateId(templateId);
        coupon.setStatus(COUPON_STATUS_AVAILABLE);
        coupon.setReceivedAt(now);
        coupon.setExpiredAt(t.getEndTime());
        coupon.setCreatedAt(now);
        coupon.setUpdatedAt(now);
        userCouponMapper.insert(coupon);
        // 3) 扣减并释放冻结（事务回滚时冻结一并回滚）
        pointsService.deductFromFrozen(userId, need, "exchange_coupon", String.valueOf(coupon.getId()), "兑换优惠券扣减");
        log.info("[COUPON] 积分兑换券 userId={} templateId={} couponId={} points={}", userId, templateId, coupon.getId(), need);
        return toVoWithTemplate(coupon);
    }

    @Override
    public PageResult<CouponTemplateVO> adminPage(int page, int size) {
        Page<CouponTemplate> p = templateMapper.selectPage(Page.of(page, size),
                Wrappers.<CouponTemplate>lambdaQuery().orderByDesc(CouponTemplate::getCreatedAt));
        return PageResult.of(p.getRecords().stream().map(CouponTemplateVO::of).toList(),
                p.getTotal(), page, size);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CouponTemplateVO create(CouponTemplateCreateRequest request) {
        long now = Instant.now().toEpochMilli();
        CouponTemplate t = new CouponTemplate();
        t.setName(request.getName());
        t.setCouponType(request.getCouponType());
        t.setDiscountFen(request.getDiscountFen());
        t.setDiscountPct(request.getDiscountPct());
        t.setMinOrderFen(request.getMinOrderFen() == null ? 0 : request.getMinOrderFen());
        t.setMaxDiscountFen(request.getMaxDiscountFen());
        t.setTotalCount(request.getTotalCount() == null ? 0 : request.getTotalCount());
        t.setClaimedCount(0);
        t.setUsedCount(0);
        t.setPerUserLimit(request.getPerUserLimit() == null ? 1 : request.getPerUserLimit());
        t.setPointsRequired(request.getPointsRequired() == null ? 100 : request.getPointsRequired());
        t.setScope(request.getScope() == null ? "errand" : request.getScope());
        t.setStartTime(request.getStartTime());
        t.setEndTime(request.getEndTime());
        t.setStatus("active");
        t.setDescription(request.getDescription());
        t.setCreatedAt(now);
        t.setUpdatedAt(now);
        templateMapper.insert(t);
        return CouponTemplateVO.of(t);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CouponTemplateVO update(Long id, CouponTemplateUpdateRequest request) {
        CouponTemplate t = templateMapper.selectById(id);
        if (t == null) {
            throw BizException.of(ResultCode.COUPON_NOT_FOUND);
        }
        if (request.getName() != null) {
            t.setName(request.getName());
        }
        if (request.getCouponType() != null) {
            t.setCouponType(request.getCouponType());
        }
        if (request.getDiscountFen() != null) {
            t.setDiscountFen(request.getDiscountFen());
        }
        if (request.getDiscountPct() != null) {
            t.setDiscountPct(request.getDiscountPct());
        }
        if (request.getMinOrderFen() != null) {
            t.setMinOrderFen(request.getMinOrderFen());
        }
        if (request.getMaxDiscountFen() != null) {
            t.setMaxDiscountFen(request.getMaxDiscountFen());
        }
        if (request.getTotalCount() != null) {
            t.setTotalCount(request.getTotalCount());
        }
        if (request.getPerUserLimit() != null) {
            t.setPerUserLimit(request.getPerUserLimit());
        }
        if (request.getPointsRequired() != null) {
            t.setPointsRequired(request.getPointsRequired());
        }
        if (request.getScope() != null) {
            t.setScope(request.getScope());
        }
        if (request.getStartTime() != null) {
            t.setStartTime(request.getStartTime());
        }
        if (request.getEndTime() != null) {
            t.setEndTime(request.getEndTime());
        }
        if (request.getStatus() != null) {
            t.setStatus(request.getStatus());
        }
        if (request.getDescription() != null) {
            t.setDescription(request.getDescription());
        }
        t.setUpdatedAt(Instant.now().toEpochMilli());
        templateMapper.updateById(t);
        return CouponTemplateVO.of(t);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        CouponTemplate t = templateMapper.selectById(id);
        if (t == null) {
            throw BizException.of(ResultCode.COUPON_NOT_FOUND);
        }
        t.setDeletedAt(Instant.now().toEpochMilli());
        t.setUpdatedAt(Instant.now().toEpochMilli());
        templateMapper.updateById(t);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int expireScan(int batchSize) {
        int size = batchSize <= 0 ? DEFAULT_EXPIRE_BATCH : Math.min(batchSize, MAX_EXPIRE_BATCH);
        long now = Instant.now().toEpochMilli();
        // 单条 UPDATE ... LIMIT 直接改，不先查后改：券过期没有派生账务，无需逐条读出来
        int updated = userCouponMapper.update(null, Wrappers.<UserCoupon>lambdaUpdate()
                .eq(UserCoupon::getStatus, COUPON_STATUS_AVAILABLE)
                .isNotNull(UserCoupon::getExpiredAt)
                .lt(UserCoupon::getExpiredAt, now)
                .set(UserCoupon::getStatus, COUPON_STATUS_EXPIRED)
                .set(UserCoupon::getUpdatedAt, now)
                .last("LIMIT " + size));
        if (updated > 0) {
            log.info("[COUPON] 过期扫描：{} 张券置为 expired", updated);
        }
        return updated;
    }

    private UserCouponVO toVoWithTemplate(UserCoupon coupon) {
        UserCouponVO vo = UserCouponVO.of(coupon);
        if (coupon.getTemplateId() != null) {
            vo.setTemplate(CouponTemplateVO.of(templateMapper.selectById(coupon.getTemplateId())));
        }
        return vo;
    }
}
