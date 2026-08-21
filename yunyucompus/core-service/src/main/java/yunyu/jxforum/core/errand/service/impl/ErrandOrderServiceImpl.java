package yunyu.jxforum.core.errand.service.impl;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.content.service.AuditDecision;
import yunyu.jxforum.core.content.service.ContentAuditService;
import yunyu.jxforum.core.errand.dto.AdminErrandOrderQuery;
import yunyu.jxforum.core.errand.dto.ErrandCancelRequest;
import yunyu.jxforum.core.errand.dto.ErrandDeliverRequest;
import yunyu.jxforum.core.errand.dto.ErrandOrderCreateRequest;
import yunyu.jxforum.core.errand.dto.ErrandOrderQuery;
import yunyu.jxforum.core.errand.entity.ErrandOrder;
import yunyu.jxforum.core.errand.mapper.ErrandOrderMapper;
import yunyu.jxforum.core.errand.review.service.ErrandReviewService;
import yunyu.jxforum.core.errand.review.vo.ErrandReviewVO;
import yunyu.jxforum.core.errand.service.ErrandOrderService;
import yunyu.jxforum.core.errand.vo.ErrandOrderPayVO;
import yunyu.jxforum.core.errand.vo.ErrandOrderVO;
import yunyu.jxforum.core.errand.vo.ErrandTransferVO;
import yunyu.jxforum.core.payment.constant.PaymentConstants;
import yunyu.jxforum.core.payment.entity.PaymentOrder;
import yunyu.jxforum.core.payment.entity.PaymentRefund;
import yunyu.jxforum.core.payment.entity.PaymentTransfer;
import yunyu.jxforum.core.payment.service.PaymentService;
import yunyu.jxforum.core.runner.service.RunnerService;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.support.event.DomainEventPublisher;
import yunyu.jxforum.core.user.entity.User;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.UserBriefVO;
import yunyu.jxforum.core.social.service.SocialService;
import yunyu.jxforum.core.support.lock.RedisDistributedLock;
import yunyu.jxforum.core.support.config.SysConfigReader;

/**
 * 跑腿订单服务实现（设计文档 4.1）。
 *
 * <p>完整状态机：发布 → 支付 → 接单 → 开始 → 送达 → 确认 → 转账 → 完成 / 取消退款。
 * <p>资金链路统一收敛到<b>支付中心</b> {@link PaymentService}：
 * ① {@link #pay} 调支付中心发起 JSAPI 支付；
 * ② {@link #confirm} 经 transfer_processing 中间态，调支付中心发起商家转账到跑腿员零钱；
 * ③ 取消退款调支付中心 refund；
 * ④ 支付/转账/退款结果由 {@code ErrandPaymentHandler}（实现 {@link yunyu.jxforum.core.payment.handler.PaymentBizHandler}）
 *    在支付中心同事务内回调本服务，保证"资金台账 ↔ 订单状态"一致推进。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ErrandOrderServiceImpl implements ErrandOrderService {

    private final ErrandOrderMapper orderMapper;
    private final UserService userService;
    private final SocialService socialService;
    private final RunnerService runnerService;
    private final ErrandReviewService reviewService;
    private final StringRedisTemplate stringRedisTemplate;
    private final DomainEventPublisher eventPublisher;
    private final PaymentService paymentService;
    private final RedisDistributedLock redisLock;
    private final SysConfigReader sysConfigReader;
    private final ContentAuditService contentAuditService;

    private static final String ERRAND_CONFIRM_LOCK = "errand:confirm-lock:";
    private static final Set<String> TRANSFER_REUSABLE = Set.of(
            PaymentConstants.TRANSFER_STATUS_ACCEPTED,
            PaymentConstants.TRANSFER_STATUS_PROCESSING,
            PaymentConstants.TRANSFER_STATUS_WAIT_USER_CONFIRM,
            PaymentConstants.TRANSFER_STATUS_SUCCESS);

    private static final int DEFAULT_DEADLINE_MINS = 60;

    private static final String CFG_ERRAND_COMMISSION_ENABLED = "errand_commission_enabled";
    private static final String CFG_ERRAND_COMMISSION_RATE = "errand_commission_rate";
    private static final String CFG_ERRAND_COUPON_WAIVER_ENABLED = "errand_coupon_waiver_enabled";
    private static final int DEFAULT_COMMISSION_RATE = 5;
    private static final Set<String> SUPPORTED_ERRAND_TYPES = Set.of("FETCH", "SEND", "HELP");

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ErrandOrderVO create(Long userId, ErrandOrderCreateRequest request) {
        User publisher = userService.requireActiveUser(userId);

        if (!SUPPORTED_ERRAND_TYPES.contains(request.getType())) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "不支持的跑腿类型：" + request.getType());
        }

        AuditDecision titleDecision = contentAuditService.audit(
                request.getTitle(), CoreConstants.FILTER_SCOPE_POST, publisher.getOpenId());
        AuditDecision detailDecision = contentAuditService.audit(
                request.getDetail(), CoreConstants.FILTER_SCOPE_POST, publisher.getOpenId());
        AuditDecision pickupDecision = contentAuditService.audit(
                request.getPickup(), CoreConstants.FILTER_SCOPE_POST, publisher.getOpenId());
        AuditDecision deliveryDecision = contentAuditService.audit(
                request.getDelivery(), CoreConstants.FILTER_SCOPE_POST, publisher.getOpenId());
        if (titleDecision.blocked() || titleDecision.needReview()
                || detailDecision.blocked() || detailDecision.needReview()
                || pickupDecision.blocked() || pickupDecision.needReview()
                || deliveryDecision.blocked() || deliveryDecision.needReview()) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "跑腿内容涉嫌违规，发布失败");
        }

        // 平台按 sys_config 费率收取真实信息服务费（交平台运营）；优惠券可免手续费（见 computeCommission）
        ErrandOrder order = new ErrandOrder();
        order.setOrderNo(generateOrderNo());
        order.setTitle(titleDecision.text());
        order.setPriceFen(request.getPriceFen());
        // 平台手续费（真实服务费，交平台运营）：按 sys_config 费率计算；使用优惠券免除手续费。
        int commissionFen = computeCommission(request.getPriceFen(), request.getCouponId());
        order.setType(request.getType());
        order.setCouponId(request.getCouponId());
        order.setCommissionFen(commissionFen);
        order.setTotalPayFen(request.getPriceFen() + commissionFen);
        order.setPickup(pickupDecision.text());
        order.setDelivery(deliveryDecision.text());
        order.setPickupLatitude(request.getPickupLatitude());
        order.setPickupLongitude(request.getPickupLongitude());
        order.setDeliveryLatitude(request.getDeliveryLatitude());
        order.setDeliveryLongitude(request.getDeliveryLongitude());
        order.setDetail(detailDecision.text());
        order.setSchoolId(request.getSchoolId());
        order.setCampusId(request.getCampusId());
        order.setPublisherId(userId);
        order.setPublisherName(publisher.getNickname());
        order.setStatus(CoreConstants.ERRAND_STATUS_PENDING_PAYMENT);
        order.setPaymentStatus(CoreConstants.PAYMENT_STATUS_PENDING);
        // 默认罚金比例：接单后取消扣 10% 作为跑腿员补偿
        order.setCancelPenaltyPct(CoreConstants.DEFAULT_CANCEL_PENALTY_PCT);
        int deadlineMins = request.getDeadlineMins() != null ? request.getDeadlineMins() : DEFAULT_DEADLINE_MINS;
        order.setDeadlineAt(System.currentTimeMillis() + (long) deadlineMins * 60_000L);
        order.setSourceSystem(CoreConstants.SOURCE_MINIAPP);
        orderMapper.insert(order);

        eventPublisher.publish(CommonConstants.EVENT_ERRAND_ORDER_CREATED,
                DomainEventPublisher.payload("orderId", order.getId(), "publisherId", userId,
                        "schoolId", order.getSchoolId(), "campusId", order.getCampusId()));
        log.info("[ERRAND] 新订单 orderId={} publisher={} title={}", order.getId(), userId, order.getTitle());
        return toVo(order, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ErrandOrderPayVO pay(Long userId, Long orderId) {
        ErrandOrder order = requireOrder(orderId);
        if (!Objects.equals(order.getPublisherId(), userId)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        if (!CoreConstants.ERRAND_STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
            throw BizException.of(ResultCode.TRADE_PAY_REPEATED);
        }
        // 通过支付中心发起 JSAPI 支付（mock 自动成功 → 由 ErrandPaymentHandler 推进订单；
        // real 模式返回预支付参数，等待微信回调驱动）
        User publisher = userService.requireActiveUser(userId);
        int amountFen = order.getTotalPayFen() != null ? order.getTotalPayFen() : order.getPriceFen();
        PaymentService.PrepayVO prepay = paymentService.createPayment(new PaymentService.CreatePaymentCommand(
                PaymentConstants.BIZ_ERRAND, orderId, userId, publisher.getOpenId(),
                amountFen, "跑腿订单-" + order.getTitle()));
        log.info("[ERRAND] 订单发起支付 orderId={} outTradeNo={} amountFen={}",
                orderId, prepay.outTradeNo(), amountFen);
        return ErrandOrderPayVO.of(toVo(requireOrder(orderId), userId), prepay);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ErrandOrderVO accept(Long userId, Long orderId) {
        User runner = userService.requireActiveUser(userId);
        // 校验跑腿员校园认证 + 实名认证均已通过
        runnerService.requireCertified(userId);

        ErrandOrder order = requireOrder(orderId);
        if (!CoreConstants.ERRAND_STATUS_WAITING_RUNNER.equals(order.getStatus())) {
            throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
        }
        // 接单截止：超过 deadlineAt 的待接单订单不再接受（超时扫描会稍后自动取消+退款）
        if (order.getDeadlineAt() != null && order.getDeadlineAt() < System.currentTimeMillis()) {
            throw new BizException(ResultCode.TRADE_ORDER_STATUS_INVALID, "订单已过接单截止时间，不再接受接单");
        }
        if (Objects.equals(order.getPublisherId(), userId)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        // 跑腿员活跃订单数限制：同一跑腿员同时只能持有 1 个活跃订单
        long activeOrders = orderMapper.selectCount(Wrappers.<ErrandOrder>lambdaQuery()
                .eq(ErrandOrder::getRunnerId, userId)
                .in(ErrandOrder::getStatus,
                        CoreConstants.ERRAND_STATUS_ACCEPTED,
                        CoreConstants.ERRAND_STATUS_IN_PROGRESS,
                        CoreConstants.ERRAND_STATUS_WAITING_CONFIRM,
                        CoreConstants.ERRAND_STATUS_TRANSFER_PROCESSING));
        if (activeOrders >= CoreConstants.RUNNER_MAX_ACTIVE_ORDERS) {
            throw new BizException(ResultCode.TRADE_ORDER_STATUS_INVALID, "您还有未完成的订单，请先完成后再接单");
        }
        // 校区匹配：订单指定了校区且跑腿员有认证校区时校验
        if (order.getCampusId() != null) {
            Long runnerCampus = runnerService.getCertifiedCampusId(userId);
            if (runnerCampus != null && !Objects.equals(runnerCampus, order.getCampusId())) {
                throw BizException.of(ResultCode.BIZ_CAMPUS_NOT_MATCH);
            }
        }

        String lockKey = CommonConstants.LOCK_PREFIX + "errand:" + orderId;
        boolean locked = Boolean.TRUE.equals(stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, "1", Duration.ofSeconds(10)));
        if (!locked) {
            throw BizException.of(ResultCode.TRADE_ORDER_LOCKED);
        }
        try {
            ErrandOrder patch = new ErrandOrder();
            patch.setId(orderId);
            patch.setRunnerId(userId);
            patch.setRunnerName(runner.getNickname());
            patch.setStatus(CoreConstants.ERRAND_STATUS_ACCEPTED);
            patch.setAcceptedAt(System.currentTimeMillis());
            int rows = orderMapper.update(patch, Wrappers.<ErrandOrder>lambdaUpdate()
                    .eq(ErrandOrder::getId, orderId)
                    .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_WAITING_RUNNER));
            if (rows == 0) {
                throw BizException.of(ResultCode.TRADE_ORDER_LOCKED);
            }
        } finally {
            stringRedisTemplate.delete(lockKey);
        }

        runnerService.incrTotalOrders(userId);
        eventPublisher.publish(CommonConstants.EVENT_ERRAND_ORDER_ACCEPTED,
                DomainEventPublisher.payload("orderId", orderId, "runnerId", userId, "publisherId", order.getPublisherId()));
        log.info("[ERRAND] 接单 orderId={} runner={}", orderId, userId);
        return toVo(requireOrder(orderId), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ErrandOrderVO start(Long userId, Long orderId) {
        ErrandOrder order = requireOrder(orderId);
        if (!Objects.equals(order.getRunnerId(), userId)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        if (!CoreConstants.ERRAND_STATUS_ACCEPTED.equals(order.getStatus())) {
            throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
        }
        // accepted → in_progress：跑腿员开始执行。条件更新兜底并发。
        ErrandOrder patch = new ErrandOrder();
        patch.setId(orderId);
        patch.setStatus(CoreConstants.ERRAND_STATUS_IN_PROGRESS);
        int rows = orderMapper.update(patch, Wrappers.<ErrandOrder>lambdaUpdate()
                .eq(ErrandOrder::getId, orderId)
                .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_ACCEPTED));
        if (rows == 0) {
            throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
        }
        log.info("[ERRAND] 开始执行 orderId={} runner={}", orderId, userId);
        return toVo(requireOrder(orderId), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ErrandOrderVO deliver(Long userId, Long orderId, ErrandDeliverRequest request) {
        ErrandOrder order = requireOrder(orderId);
        if (!Objects.equals(order.getRunnerId(), userId)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        if (!CoreConstants.ERRAND_STATUS_IN_PROGRESS.equals(order.getStatus())) {
            throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
        }
        ErrandOrder patch = new ErrandOrder();
        patch.setId(orderId);
        patch.setFinishRemark(request.getFinishRemark());
        patch.setFinishImages(request.getFinishImages());
        patch.setStatus(CoreConstants.ERRAND_STATUS_WAITING_CONFIRM);
        patch.setDeliveredAt(System.currentTimeMillis());
        int rows = orderMapper.update(patch, Wrappers.<ErrandOrder>lambdaUpdate()
                .eq(ErrandOrder::getId, orderId)
                .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_IN_PROGRESS));
        if (rows == 0) {
            throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
        }
        log.info("[ERRAND] 提交完成凭证 orderId={}", orderId);
        return toVo(requireOrder(orderId), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ErrandTransferVO confirm(Long userId, Long orderId) {
        // 分布式锁串行化两个确认入口（手动确认 / 48h 自动确认），杜绝并发双出款
        return redisLock.tryWithLock(ERRAND_CONFIRM_LOCK + orderId, 30, () -> {
            ErrandOrder order = requireOrder(orderId);
            if (!Objects.equals(order.getPublisherId(), userId)) {
                throw BizException.of(ResultCode.AUTH_FORBIDDEN);
            }
            if (!CoreConstants.ERRAND_STATUS_WAITING_CONFIRM.equals(order.getStatus())) {
                throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
            }
            // 先发起商家转账（doTransfer 内部复用本单已有进行中/已完成转账，防并发双出款），
            // 成功后再推进订单状态，避免"订单已置 transfer_processing 但转账失败"导致卡死。
            PaymentTransfer transfer = doTransfer(order, order.getPublisherId());
            // waiting_confirm → transfer_processing（条件更新兜底并发）
            ErrandOrder transferPatch = new ErrandOrder();
            transferPatch.setId(orderId);
            transferPatch.setStatus(CoreConstants.ERRAND_STATUS_TRANSFER_PROCESSING);
            transferPatch.setConfirmedAt(System.currentTimeMillis());
            transferPatch.setTransferStatus(CoreConstants.TRANSFER_STATUS_ACCEPTED);
            transferPatch.setTransferOutBillNo(transfer.getOutBillNo());
            int rows = orderMapper.update(transferPatch, Wrappers.<ErrandOrder>lambdaUpdate()
                    .eq(ErrandOrder::getId, orderId)
                    .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_WAITING_CONFIRM));
            if (rows == 0) {
                throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
            }
            return ErrandTransferVO.of(paymentService.getTransferByOutBillNo(transfer.getOutBillNo()));
        });
    }

    /**
     * 发起商家转账（供 confirm / systemAutoConfirm 复用）。
     * <p>失败抛异常（不返回假成功），由调用方决定订单是否停留 waiting_confirm 等待重试。
     */
    private PaymentTransfer doTransfer(ErrandOrder order, Long operatorId) {
        // 复用本单已有进行中/已完成的转账，避免并发下重复向微信发起真实打款
        PaymentTransfer existing = paymentService.latestTransfer(PaymentConstants.BIZ_ERRAND, order.getId());
        if (existing != null && TRANSFER_REUSABLE.contains(existing.getStatus())) {
            return existing;
        }
        int transferAmount = order.getPriceFen();
        User runner = userService.requireActiveUser(order.getRunnerId());
        return paymentService.createTransfer(new PaymentService.CreateTransferCommand(
                PaymentConstants.BIZ_ERRAND, order.getId(), order.getPublisherId(),
                order.getRunnerId(), runner.getOpenId(), transferAmount,
                order.getRunnerName(), "跑腿赏金-" + order.getOrderNo()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long userId, Long orderId, ErrandCancelRequest request) {
        ErrandOrder order = requireOrder(orderId);
        boolean publisher = Objects.equals(order.getPublisherId(), userId);
        boolean runner = Objects.equals(order.getRunnerId(), userId);
        if (!publisher && !runner) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        Set<String> publisherCancellable = Set.of(
                CoreConstants.ERRAND_STATUS_PENDING_PAYMENT,
                CoreConstants.ERRAND_STATUS_WAITING_RUNNER,
                CoreConstants.ERRAND_STATUS_ACCEPTED,
                CoreConstants.ERRAND_STATUS_IN_PROGRESS,
                CoreConstants.ERRAND_STATUS_WAITING_CONFIRM);
        Set<String> runnerCancellable = Set.of(
                CoreConstants.ERRAND_STATUS_ACCEPTED,
                CoreConstants.ERRAND_STATUS_IN_PROGRESS);
        if (publisher && !publisherCancellable.contains(order.getStatus())) {
            throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
        }
        if (runner && !runnerCancellable.contains(order.getStatus())) {
            throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
        }

        // 捕捉校验时的状态，下面用条件更新兜底并发：状态已被别人推进则放弃本次取消
        String before = order.getStatus();
        int refundFen = computeRefundFen(order);
        boolean needRefund = refundFen > 0;
        // 罚金补偿：发单人在接单后取消，罚金部分补偿给跑腿员
        int compensationFen = 0;
        if (publisher && runner) {
            int total = order.getTotalPayFen() != null
                    ? order.getTotalPayFen()
                    : (order.getPriceFen() != null ? order.getPriceFen() : 0);
            int penaltyPct = order.getCancelPenaltyPct() != null ? order.getCancelPenaltyPct() : 0;
            compensationFen = total * penaltyPct / 100;
        }
        ErrandOrder patch = new ErrandOrder();
        patch.setId(orderId);
        patch.setStatus(CoreConstants.ERRAND_STATUS_CANCELLED);
        patch.setCancelReason(request.getReason());
        // 退款先标记 pending，取消成功后再通过 PaymentClient 执行
        patch.setRefundStatus(needRefund ? CoreConstants.REFUND_STATUS_PENDING : CoreConstants.REFUND_STATUS_NONE);
        patch.setRefundFen(needRefund ? refundFen : null);
        patch.setRefundReason(request.getReason());
        patch.setRunnerCompensationFen(compensationFen > 0 ? compensationFen : null);
        int rows = orderMapper.update(patch, Wrappers.<ErrandOrder>lambdaUpdate()
                .eq(ErrandOrder::getId, orderId)
                .eq(ErrandOrder::getStatus, before));
        if (rows == 0) {
            throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
        }
        // 未支付单取消：关闭微信侧订单，防止取消后用户仍可付款（失败由对账兜底）
        if (CoreConstants.ERRAND_STATUS_PENDING_PAYMENT.equals(before)) {
            closeWxOrderIfAny(orderId);
        }
        // 取消成功后执行退款（经支付中心，金额原子预留防超额）
        if (needRefund) {
            doRefund(orderId, order, refundFen, request.getReason());
        }
        if (runner) {
            runnerService.incrTotalCancelled(userId);
        }
        log.info("[ERRAND] 取消订单 orderId={} by={} refundFen={}", orderId, userId, refundFen);
    }

    private void closeWxOrderIfAny(Long orderId) {
        try {
            PaymentOrder po = paymentService.getPaymentByBusiness(PaymentConstants.BIZ_ERRAND, orderId);
            if (po != null && po.getOutTradeNo() != null) {
                paymentService.closeTrade(po.getOutTradeNo());
            }
        } catch (Exception e) {
            log.warn("[ERRAND] 取消未支付单关闭微信订单失败（对账兜底） orderId={} cause={}", orderId, e.getMessage());
        }
    }

    @Override
    public PageResult<ErrandOrderVO> feed(ErrandOrderQuery query, Long userId) {
        Set<Long> invisible = socialService.invisibleUserIds(userId);
        LambdaQueryWrapper<ErrandOrder> wrapper = Wrappers.<ErrandOrder>lambdaQuery()
                .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_WAITING_RUNNER)
                .eq(query.getSchoolId() != null, ErrandOrder::getSchoolId, query.getSchoolId())
                .eq(query.getCampusId() != null, ErrandOrder::getCampusId, query.getCampusId())
                .like(StringUtils.hasText(query.getKeyword()), ErrandOrder::getTitle, query.getKeyword())
                .notIn(!invisible.isEmpty(), ErrandOrder::getPublisherId, invisible)
                .orderByDesc(ErrandOrder::getId);
        Page<ErrandOrder> page = orderMapper.selectPage(Page.of(query.getPage(), query.getSize()), wrapper);
        return PageResult.of(toVoList(page.getRecords(), userId), page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public PageResult<ErrandOrderVO> myOrders(Long userId, String role, PageQuery query) {
        LambdaQueryWrapper<ErrandOrder> wrapper = Wrappers.<ErrandOrder>lambdaQuery();
        if ("runner".equals(role)) {
            wrapper.eq(ErrandOrder::getRunnerId, userId);
        } else if ("publisher".equals(role)) {
            wrapper.eq(ErrandOrder::getPublisherId, userId);
        } else {
            wrapper.and(w -> w.eq(ErrandOrder::getPublisherId, userId).or().eq(ErrandOrder::getRunnerId, userId));
        }
        wrapper.orderByDesc(ErrandOrder::getCreatedAt);
        Page<ErrandOrder> page = orderMapper.selectPage(Page.of(query.getPage(), query.getSize()), wrapper);
        return PageResult.of(toVoList(page.getRecords(), userId), page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public PageResult<ErrandOrderVO> adminPage(AdminErrandOrderQuery query) {
        LambdaQueryWrapper<ErrandOrder> wrapper = Wrappers.<ErrandOrder>lambdaQuery()
                .eq(query.getId() != null, ErrandOrder::getId, query.getId())
                .eq(StringUtils.hasText(query.getStatus()), ErrandOrder::getStatus, query.getStatus())
                .eq(StringUtils.hasText(query.getPaymentStatus()), ErrandOrder::getPaymentStatus, query.getPaymentStatus())
                .eq(query.getSchoolId() != null, ErrandOrder::getSchoolId, query.getSchoolId())
                .eq(query.getCampusId() != null, ErrandOrder::getCampusId, query.getCampusId())
                .eq(query.getPublisherId() != null, ErrandOrder::getPublisherId, query.getPublisherId())
                .eq(query.getRunnerId() != null, ErrandOrder::getRunnerId, query.getRunnerId())
                .and(StringUtils.hasText(query.getKeyword()), w -> w
                        .like(ErrandOrder::getOrderNo, query.getKeyword())
                        .or().like(ErrandOrder::getTitle, query.getKeyword()))
                .orderByDesc(ErrandOrder::getId);
        Page<ErrandOrder> page = orderMapper.selectPage(Page.of(query.getPage(), query.getSize()), wrapper);
        return PageResult.of(toVoList(page.getRecords(), null), page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminCancel(Long adminId, Long orderId, String reason) {
        ErrandOrder order = requireOrder(orderId);
        if (CoreConstants.ERRAND_STATUS_CANCELLED.equals(order.getStatus())
                || CoreConstants.ERRAND_STATUS_COMPLETED.equals(order.getStatus())) {
            throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
        }
        // 捕捉校验时的状态做条件更新，避免与用户侧取消/确认并发互相覆盖
        String before = order.getStatus();
        int refundFen = order.getTotalPayFen() != null ? order.getTotalPayFen() : 0;
        ErrandOrder patch = new ErrandOrder();
        patch.setId(orderId);
        patch.setStatus(CoreConstants.ERRAND_STATUS_CANCELLED);
        patch.setCancelReason(reason);
        patch.setRefundStatus(refundFen > 0 ? CoreConstants.REFUND_STATUS_PENDING : CoreConstants.REFUND_STATUS_NONE);
        patch.setRefundFen(refundFen > 0 ? refundFen : null);
        patch.setRefundReason(reason);
        int rows = orderMapper.update(patch, Wrappers.<ErrandOrder>lambdaUpdate()
                .eq(ErrandOrder::getId, orderId)
                .eq(ErrandOrder::getStatus, before));
        if (rows == 0) {
            throw BizException.of(ResultCode.TRADE_ORDER_STATUS_INVALID);
        }
        // 未支付单取消：关闭微信侧订单，防止取消后用户仍可付款（失败由对账兜底）
        if (CoreConstants.ERRAND_STATUS_PENDING_PAYMENT.equals(before)) {
            closeWxOrderIfAny(orderId);
        }
        // 取消成功后执行退款（经支付中心，金额原子预留防超额）
        if (refundFen > 0) {
            doRefund(orderId, order, refundFen, reason);
        }
        log.info("[ADMIN] 取消订单 orderId={} adminId={} reason={}", orderId, adminId, reason);
    }

    @Override
    public ErrandOrderVO detail(Long orderId, Long userId) {
        ErrandOrder order = requireOrder(orderId);
        // 越权校验：仅发布人 / 接单人 / 管理员可读；这里按小程序端语义，订单相关双方均可看
        boolean publisher = Objects.equals(order.getPublisherId(), userId);
        boolean runner = Objects.equals(order.getRunnerId(), userId);
        boolean isRelated = publisher || runner;
        if (!isRelated) {
            // 非相关方：仅允许查看公开态（待接单大厅单本就公开，这里放宽到任意登录用户可读详情）
            if (!CoreConstants.ERRAND_STATUS_WAITING_RUNNER.equals(order.getStatus())
                    && !CoreConstants.ERRAND_STATUS_COMPLETED.equals(order.getStatus())) {
                throw BizException.of(ResultCode.AUTH_FORBIDDEN);
            }
        }
        ErrandOrderVO vo = toVo(order, userId);
        // 非相关方查看已完成订单时脱敏：隐藏详细地址、完成凭证等隐私信息
        if (!isRelated && CoreConstants.ERRAND_STATUS_COMPLETED.equals(order.getStatus())) {
            vo.setDetail(null);
            vo.setPickup(null);
            vo.setDelivery(null);
            vo.setFinishRemark(null);
            vo.setFinishImages(null);
        }
        // 内嵌评价（已完成订单才有）
        ErrandReviewVO review = reviewService.reviewByOrder(orderId);
        vo.setReview(review);
        return vo;
    }

    @Override
    public ErrandOrder requireOrder(Long orderId) {
        ErrandOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw BizException.of(ResultCode.TRADE_ORDER_NOT_FOUND);
        }
        return order;
    }

    /* ---------- 资金链路回调（由支付中心 ErrandPaymentHandler 在同事务内回调） ---------- */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmPay(PaymentOrder order) {
        Long orderId = order.getBusinessId();
        ErrandOrder exist = requireOrder(orderId);
        if (CoreConstants.ERRAND_STATUS_CANCELLED.equals(exist.getStatus())) {
            // 微信支付与业务取消可能并发：事务内只记录可靠补偿意图，微信退款由定时任务在事务外执行。
            ErrandOrder patch = new ErrandOrder();
            patch.setId(orderId);
            patch.setPaymentStatus(CoreConstants.PAYMENT_STATUS_SUCCESS);
            patch.setPaymentTransactionId(order.getTransactionId());
            patch.setPaidAt(order.getPaidAt() != null ? order.getPaidAt() : System.currentTimeMillis());
            patch.setRefundStatus(CoreConstants.REFUND_STATUS_PENDING);
            patch.setRefundFen(order.getAmountFen());
            patch.setRefundReason("订单取消与支付成功并发，系统自动原路退款");
            orderMapper.update(patch, Wrappers.<ErrandOrder>lambdaUpdate()
                    .eq(ErrandOrder::getId, orderId)
                    .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_CANCELLED)
                    .ne(ErrandOrder::getRefundStatus, CoreConstants.REFUND_STATUS_SUCCESS));
            log.warn("[ERRAND] 已取消订单收到支付成功，已登记自动退款 orderId={} outTradeNo={} amountFen={}",
                    orderId, order.getOutTradeNo(), order.getAmountFen());
            return;
        }
        if (!CoreConstants.ERRAND_STATUS_PENDING_PAYMENT.equals(exist.getStatus())) {
            return; // 幂等：已处理
        }
        ErrandOrder patch = new ErrandOrder();
        patch.setId(orderId);
        patch.setStatus(CoreConstants.ERRAND_STATUS_WAITING_RUNNER);
        patch.setPaymentStatus(CoreConstants.PAYMENT_STATUS_SUCCESS);
        patch.setPaymentTransactionId(order.getTransactionId());
        patch.setPaidAt(System.currentTimeMillis());
        int rows = orderMapper.update(patch, Wrappers.<ErrandOrder>lambdaUpdate()
                .eq(ErrandOrder::getId, orderId)
                .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_PENDING_PAYMENT));
        if (rows > 0) {
            log.info("[ERRAND] 支付成功落地 orderId={} txnId={}", orderId, order.getTransactionId());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmTransfer(PaymentTransfer transfer) {
        Long orderId = transfer.getBusinessId();
        ErrandOrder order = requireOrder(orderId);
        if (!CoreConstants.ERRAND_STATUS_TRANSFER_PROCESSING.equals(order.getStatus())) {
            return; // 幂等：已处理
        }
        ErrandOrder patch = new ErrandOrder();
        patch.setId(orderId);
        patch.setStatus(CoreConstants.ERRAND_STATUS_COMPLETED);
        patch.setSettledAt(System.currentTimeMillis());
        patch.setTransferStatus(CoreConstants.TRANSFER_STATUS_SUCCESS);
        patch.setTransferBillNo(transfer.getTransferBillNo());
        int rows = orderMapper.update(patch, Wrappers.<ErrandOrder>lambdaUpdate()
                .eq(ErrandOrder::getId, orderId)
                .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_TRANSFER_PROCESSING));
        if (rows > 0) {
            runnerService.incrTotalCompleted(order.getRunnerId());
            eventPublisher.publish(CommonConstants.EVENT_ERRAND_ORDER_COMPLETED,
                    DomainEventPublisher.payload("orderId", orderId, "publisherId", order.getPublisherId(),
                            "runnerId", order.getRunnerId()));
            log.info("[ERRAND] 转账成功落地 orderId={} billNo={}", orderId, transfer.getTransferBillNo());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmTransferFail(PaymentTransfer transfer) {
        Long orderId = transfer.getBusinessId();
        ErrandOrder patch = new ErrandOrder();
        patch.setId(orderId);
        patch.setTransferStatus(CoreConstants.TRANSFER_STATUS_FAILED);
        patch.setTransferOutBillNo(transfer.getOutBillNo());
        patch.setTransferBillNo(transfer.getTransferBillNo());
        patch.setTransferFailReason(transfer.getFailReason());
        orderMapper.updateById(patch);
        log.warn("[ERRAND] 转账失败落地 orderId={} reason={}", orderId, transfer.getFailReason());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmRefund(PaymentRefund refund) {
        Long orderId = refund.getBusinessId();
        ErrandOrder patch = new ErrandOrder();
        patch.setId(orderId);
        patch.setRefundStatus(CoreConstants.REFUND_STATUS_SUCCESS);
        patch.setOutRefundNo(refund.getOutRefundNo());
        patch.setRefundId(refund.getRefundId());
        patch.setRefundSuccessAt(refund.getSuccessAt());
        orderMapper.updateById(patch);
        log.info("[ERRAND] 退款成功落地 orderId={} outRefundNo={}", orderId, refund.getOutRefundNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmRefundFail(PaymentRefund refund) {
        Long orderId = refund.getBusinessId();
        ErrandOrder patch = new ErrandOrder();
        patch.setId(orderId);
        patch.setRefundStatus(CoreConstants.REFUND_STATUS_ABNORMAL);
        patch.setOutRefundNo(refund.getOutRefundNo());
        patch.setRefundFailReason(refund.getFailReason());
        orderMapper.updateById(patch);
        log.warn("[ERRAND] 退款失败/异常落地 orderId={} outRefundNo={}", orderId, refund.getOutRefundNo());
    }

    /* ================================================================ 资金链路重试 */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void systemAutoConfirm(Long orderId) {
        // 与 confirm 共用同一把锁，串行化两个入口，杜绝并发双出款
        redisLock.tryWithLock(ERRAND_CONFIRM_LOCK + orderId, 30, () -> {
            ErrandOrder order = requireOrder(orderId);
            if (!CoreConstants.ERRAND_STATUS_WAITING_CONFIRM.equals(order.getStatus())) {
                return; // 幂等：已被处理
            }
            // 先发起转账（与 confirm 一致：doTransfer 复用本单已有转账防双出款）
            PaymentTransfer transfer = doTransfer(order, order.getPublisherId());
            ErrandOrder transferPatch = new ErrandOrder();
            transferPatch.setId(orderId);
            transferPatch.setStatus(CoreConstants.ERRAND_STATUS_TRANSFER_PROCESSING);
            transferPatch.setConfirmedAt(System.currentTimeMillis());
            transferPatch.setTransferStatus(CoreConstants.TRANSFER_STATUS_ACCEPTED);
            transferPatch.setTransferOutBillNo(transfer.getOutBillNo());
            int rows = orderMapper.update(transferPatch, Wrappers.<ErrandOrder>lambdaUpdate()
                    .eq(ErrandOrder::getId, orderId)
                    .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_WAITING_CONFIRM));
            // 并发：已被处理则忽略
            log.info("[AUTO_CONFIRM] 超时自动确认+转账 orderId={} outBillNo={}", orderId, transfer.getOutBillNo());
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int retryFailedTransfers() {
        // 转账失败且订单处于 transfer_processing 的订单：用支付中心主动查单推进状态机
        List<ErrandOrder> failedOrders = orderMapper.selectList(Wrappers.<ErrandOrder>lambdaQuery()
                .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_TRANSFER_PROCESSING)
                .eq(ErrandOrder::getTransferStatus, CoreConstants.TRANSFER_STATUS_FAILED));
        if (failedOrders.isEmpty()) {
            return 0;
        }
        int successCount = 0;
        for (ErrandOrder order : failedOrders) {
            try {
                if (order.getTransferOutBillNo() != null) {
                    // 用微信查单真实状态推进（不再只重放本地态，避免 FAILED 永远卡死）
                    paymentService.syncTransfer(order.getTransferOutBillNo());
                    PaymentTransfer t = paymentService.getTransferByOutBillNo(order.getTransferOutBillNo());
                    if (t != null && PaymentConstants.TRANSFER_STATUS_SUCCESS.equals(t.getStatus())) {
                        successCount++;
                    }
                }
            } catch (Exception e) {
                log.warn("[RETRY] 转账重试失败 orderId={} cause={}", order.getId(), e.getMessage());
            }
        }
        if (successCount > 0) {
            log.info("[RETRY] 转账重试成功 {} 条（共 {} 条失败）", successCount, failedOrders.size());
        }
        return successCount;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int retryAbnormalRefunds() {
        // 退款异常订单：用支付中心主动查单推进状态机
        List<ErrandOrder> abnormalOrders = orderMapper.selectList(Wrappers.<ErrandOrder>lambdaQuery()
                .eq(ErrandOrder::getRefundStatus, CoreConstants.REFUND_STATUS_ABNORMAL));
        if (abnormalOrders.isEmpty()) {
            return 0;
        }
        int successCount = 0;
        for (ErrandOrder order : abnormalOrders) {
            try {
                if (order.getOutRefundNo() != null) {
                    // 用微信查单真实状态推进（不再只重放本地态，避免 ABNORMAL 永远卡死）
                    paymentService.syncRefund(order.getOutRefundNo());
                    PaymentRefund r = paymentService.getRefundByOutRefundNo(order.getOutRefundNo());
                    if (r != null && CoreConstants.REFUND_STATUS_SUCCESS.equals(r.getStatus())) {
                        successCount++;
                    }
                }
            } catch (Exception e) {
                log.warn("[RETRY] 退款重试失败 orderId={} cause={}", order.getId(), e.getMessage());
            }
        }
        if (successCount > 0) {
            log.info("[RETRY] 退款重试成功 {} 条（共 {} 条异常）", successCount, abnormalOrders.size());
        }
        return successCount;
    }

    @Override
    public int reconcileCancelledPaidOrders() {
        List<ErrandOrder> orders = orderMapper.selectList(Wrappers.<ErrandOrder>lambdaQuery()
                .eq(ErrandOrder::getStatus, CoreConstants.ERRAND_STATUS_CANCELLED)
                .in(ErrandOrder::getRefundStatus,
                        CoreConstants.REFUND_STATUS_NONE,
                        CoreConstants.REFUND_STATUS_PENDING,
                        CoreConstants.REFUND_STATUS_ABNORMAL));
        int handled = 0;
        for (ErrandOrder order : orders) {
            try {
                PaymentOrder payment = paymentService.getPaymentByBusiness(PaymentConstants.BIZ_ERRAND, order.getId());
                if (payment == null || (!PaymentConstants.PAY_STATUS_PAID.equals(payment.getStatus())
                        && !PaymentConstants.PAY_STATUS_REFUNDING.equals(payment.getStatus()))) {
                    continue;
                }
                PaymentRefund existingRefund = paymentService.getLatestRefund(
                        PaymentConstants.BIZ_ERRAND, order.getId(), payment.getOutTradeNo());
                if (existingRefund != null) {
                    ErrandOrder linked = new ErrandOrder();
                    linked.setId(order.getId());
                    linked.setOutRefundNo(existingRefund.getOutRefundNo());
                    linked.setRefundStatus(switch (existingRefund.getStatus()) {
                        case PaymentConstants.REFUND_STATUS_SUCCESS -> CoreConstants.REFUND_STATUS_SUCCESS;
                        case PaymentConstants.REFUND_STATUS_ABNORMAL -> CoreConstants.REFUND_STATUS_ABNORMAL;
                        default -> CoreConstants.REFUND_STATUS_PENDING;
                    });
                    orderMapper.updateById(linked);
                    if (PaymentConstants.REFUND_STATUS_SUCCESS.equals(existingRefund.getStatus())) {
                        handled++;
                        continue;
                    }
                    if (PaymentConstants.REFUND_STATUS_PROCESSING.equals(existingRefund.getStatus())) {
                        paymentService.syncRefund(existingRefund.getOutRefundNo());
                        handled++;
                        continue;
                    }
                    // ABNORMAL 先查微信；若仍异常，下面重新申请一笔退款（原预留已释放）。
                    try {
                        paymentService.syncRefund(existingRefund.getOutRefundNo());
                    } catch (Exception queryError) {
                        log.warn("[ERRAND] 异常退款查单失败，将重新申请 orderId={} outRefundNo={} cause={}",
                                order.getId(), existingRefund.getOutRefundNo(), queryError.getMessage());
                    }
                    PaymentRefund refreshed = paymentService.getRefundByOutRefundNo(existingRefund.getOutRefundNo());
                    if (refreshed != null && !PaymentConstants.REFUND_STATUS_ABNORMAL.equals(refreshed.getStatus())) {
                        handled++;
                        continue;
                    }
                }
                int refundableFen = Math.max(0,
                        (payment.getAmountFen() == null ? 0 : payment.getAmountFen())
                                - (payment.getRefundedFen() == null ? 0 : payment.getRefundedFen()));
                if (refundableFen == 0) {
                    continue;
                }
                ErrandOrder patch = new ErrandOrder();
                patch.setId(order.getId());
                patch.setPaymentStatus(CoreConstants.PAYMENT_STATUS_SUCCESS);
                patch.setPaymentTransactionId(payment.getTransactionId());
                patch.setPaidAt(payment.getPaidAt());
                patch.setRefundStatus(CoreConstants.REFUND_STATUS_PENDING);
                patch.setRefundFen(refundableFen);
                patch.setRefundReason("已取消订单支付成功，系统自动原路退款");
                orderMapper.updateById(patch);

                doRefund(order.getId(), order, refundableFen, patch.getRefundReason());
                handled++;
            } catch (Exception e) {
                ErrandOrder failed = new ErrandOrder();
                failed.setId(order.getId());
                failed.setRefundStatus(CoreConstants.REFUND_STATUS_ABNORMAL);
                orderMapper.updateById(failed);
                log.error("[ERRAND] 已取消但支付成功订单自动退款失败 orderId={}", order.getId(), e);
            }
        }
        return handled;
    }

    /* ================================================================ 内部方法 */

    /**
     * 经支付中心发起退款（金额原子预留，超额/订单不可退会抛异常）。
     * <p>成功后把 out_refund_no 写回订单，便于后续对账关联。
     */
    private void doRefund(Long orderId, ErrandOrder order, int refundFen, String reason) {
        String outTradeNo = resolveOutTradeNo(order);
        if (outTradeNo == null) {
            log.error("[ERRAND] 退款失败：找不到支付单 orderId={}", orderId);
            return;
        }
        PaymentRefund refund = paymentService.refund(new PaymentService.RefundCommand(
                PaymentConstants.BIZ_ERRAND, orderId, outTradeNo, refundFen,
                reason != null ? reason : "订单取消退款"));
        ErrandOrder patch = new ErrandOrder();
        patch.setId(orderId);
        patch.setOutRefundNo(refund.getOutRefundNo());
        if (CoreConstants.REFUND_STATUS_SUCCESS.equals(refund.getStatus())) {
            patch.setRefundStatus(CoreConstants.REFUND_STATUS_SUCCESS);
            patch.setRefundId(refund.getRefundId());
            patch.setRefundSuccessAt(refund.getSuccessAt());
        }
        orderMapper.updateById(patch);
        log.info("[ERRAND] 退款受理 orderId={} outTradeNo={} refundFen={} status={}",
                orderId, outTradeNo, refundFen, refund.getStatus());
    }

    /**
     * 解析订单对应的微信商户单号：优先用支付台账按业务关联查询（支付中心统一口径）。
     */
    private String resolveOutTradeNo(ErrandOrder order) {
        PaymentOrder po = paymentService.getPaymentByBusiness(PaymentConstants.BIZ_ERRAND, order.getId());
        return po != null ? po.getOutTradeNo() : order.getPaymentOutTradeNo();
    }

    private int computeRefundFen(ErrandOrder order) {
        if (CoreConstants.ERRAND_STATUS_PENDING_PAYMENT.equals(order.getStatus())) {
            return 0;
        }
        int total = order.getTotalPayFen() != null
                ? order.getTotalPayFen()
                : (order.getPriceFen() != null ? order.getPriceFen() : 0);
        if (CoreConstants.ERRAND_STATUS_ACCEPTED.equals(order.getStatus())
                || CoreConstants.ERRAND_STATUS_IN_PROGRESS.equals(order.getStatus())
                || CoreConstants.ERRAND_STATUS_WAITING_CONFIRM.equals(order.getStatus())) {
            int penaltyPct = order.getCancelPenaltyPct() != null ? order.getCancelPenaltyPct() : 0;
            return Math.max(0, total - total * penaltyPct / 100);
        }
        return total;
    }

    private ErrandOrderVO toVo(ErrandOrder order, Long userId) {
        ErrandOrderVO vo = ErrandOrderVO.of(order);
        vo.fillOwnership(userId);
        if (order.getPublisherId() != null) {
            vo.setPublisher(userService.briefMap(List.of(order.getPublisherId())).get(order.getPublisherId()));
        }
        if (order.getRunnerId() != null) {
            vo.setRunner(userService.briefMap(List.of(order.getRunnerId())).get(order.getRunnerId()));
        }
        return vo;
    }

    /**
     * 平台手续费（真实服务费，交平台运营）：按 sys_config 费率 计算；
     * 仅当开关 errand_coupon_waiver_enabled 开启且传入 couponId 时免手续费。
     */
    private int computeCommission(int priceFen, Long couponId) {
        boolean enabled = sysConfigReader.getBoolean(CFG_ERRAND_COMMISSION_ENABLED, true);
        if (!enabled) {
            return 0;
        }
        int rate = sysConfigReader.getInt(CFG_ERRAND_COMMISSION_RATE, DEFAULT_COMMISSION_RATE);
        if (rate <= 0) {
            return 0;
        }
        // 免手续费券：默认关闭（安全优先）。当前 core-service 无优惠券模块 Feign 客户端，
        // 无法校验券真实性/归属/是否已核销；若无条件放开，任意 couponId 即可绕过真实平台手续费。
        // 上线前须接入优惠券模块做校验+核销，或将 errand_coupon_waiver_enabled 显式置 1（接受 v1 信任模型）。
        boolean waiverEnabled = sysConfigReader.getBoolean(CFG_ERRAND_COUPON_WAIVER_ENABLED, false);
        if (waiverEnabled && couponId != null) {
            return 0;
        }
        // 用 long 防 priceFen*rate 整数溢出
        return (int) ((long) priceFen * rate / 100);
    }

    private List<ErrandOrderVO> toVoList(List<ErrandOrder> orders, Long userId) {
        if (orders.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> pubIds = new LinkedHashSet<>();
        Set<Long> runIds = new LinkedHashSet<>();
        for (ErrandOrder o : orders) {
            if (o.getPublisherId() != null) {
                pubIds.add(o.getPublisherId());
            }
            if (o.getRunnerId() != null) {
                runIds.add(o.getRunnerId());
            }
        }
        Map<Long, UserBriefVO> pubMap = userService.briefMap(pubIds);
        Map<Long, UserBriefVO> runMap = userService.briefMap(runIds);
        List<ErrandOrderVO> list = new ArrayList<>(orders.size());
        for (ErrandOrder o : orders) {
            ErrandOrderVO vo = ErrandOrderVO.of(o);
            vo.fillOwnership(userId);
            list.add(vo);
        }
        ErrandOrderVO.fillBriefs(list, pubMap, runMap);
        return list;
    }

    private String generateOrderNo() {
        return "E" + System.currentTimeMillis() + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
