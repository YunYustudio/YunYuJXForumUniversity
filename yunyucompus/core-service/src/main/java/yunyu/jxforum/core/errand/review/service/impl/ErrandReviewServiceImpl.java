package yunyu.jxforum.core.errand.review.service.impl;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Collections;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.content.service.AuditDecision;
import yunyu.jxforum.core.content.service.ContentAuditService;
import yunyu.jxforum.core.errand.entity.ErrandOrder;
import yunyu.jxforum.core.errand.mapper.ErrandOrderMapper;
import yunyu.jxforum.core.errand.review.dto.AdminErrandReviewQuery;
import yunyu.jxforum.core.errand.review.dto.ErrandReviewCreateRequest;
import yunyu.jxforum.core.errand.review.dto.ErrandReviewReplyRequest;
import yunyu.jxforum.core.errand.review.entity.ErrandReview;
import yunyu.jxforum.core.errand.review.mapper.ErrandReviewMapper;
import yunyu.jxforum.core.errand.review.service.ErrandReviewService;
import yunyu.jxforum.core.errand.review.vo.ErrandReviewVO;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.support.service.UgcImageRegistry;
import yunyu.jxforum.core.user.entity.User;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 跑腿评价服务实现（设计文档 4.2）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ErrandReviewServiceImpl implements ErrandReviewService {

    private final ErrandReviewMapper reviewMapper;
    private final ErrandOrderMapper orderMapper;
    private final UserService userService;
    private final ContentAuditService contentAuditService;
    private final UgcImageRegistry ugcImageRegistry;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ErrandReviewVO create(Long userId, Long orderId, ErrandReviewCreateRequest request) {
        User user = userService.requireActiveUser(userId);
        ErrandOrder order = orderMapper.selectById(orderId);
        if (order == null) {
            throw BizException.of(ResultCode.TRADE_ORDER_NOT_FOUND);
        }
        if (!CoreConstants.ERRAND_STATUS_COMPLETED.equals(order.getStatus())) {
            throw new BizException(ResultCode.TRADE_ORDER_STATUS_INVALID, "订单未完成，暂不可评价");
        }
        if (!Objects.equals(order.getPublisherId(), userId)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        if (reviewMapper.selectCount(Wrappers.<ErrandReview>lambdaQuery()
                .eq(ErrandReview::getOrderId, orderId)) > 0) {
            throw BizException.of(ResultCode.BIZ_REVIEW_DUPLICATED);
        }

        AuditDecision decision = contentAuditService.audit(
                request.getContent() != null ? request.getContent() : "",
                CoreConstants.FILTER_SCOPE_COMMENT,
                user.getOpenId());
        if (decision.blocked()) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "评价内容涉嫌违规，提交失败");
        }
        ugcImageRegistry.requireApproved(userId, parseImageUrls(request.getImages()));

        ErrandReview review = new ErrandReview();
        review.setOrderId(orderId);
        review.setPublisherId(userId);
        review.setRunnerId(order.getRunnerId());
        review.setOverallRating(request.getOverallRating());
        review.setSpeedRating(request.getSpeedRating());
        review.setAttitudeRating(request.getAttitudeRating());
        review.setIntegrityRating(request.getIntegrityRating());
        review.setContent(decision.text());
        review.setImages(request.getImages());
        review.setAnonymous(request.getAnonymous() != null ? request.getAnonymous() : Boolean.TRUE);
        review.setAuditStatus(decision.auditStatus());
        try {
            reviewMapper.insert(review);
        } catch (DuplicateKeyException e) {
            // uk_order_id 兜底并发重复评价，转成清晰的业务错误而非 500
            throw BizException.of(ResultCode.BIZ_REVIEW_DUPLICATED);
        }
        log.info("[REVIEW] 评价 orderId={} publisher={} rating={}", orderId, userId, request.getOverallRating());
        return toVo(review, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ErrandReviewVO reply(Long runnerId, Long reviewId, ErrandReviewReplyRequest request) {
        ErrandReview review = requireReview(reviewId);
        if (!Objects.equals(review.getRunnerId(), runnerId)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        if (review.getRunnerReply() != null) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "跑腿员仅可回复一次");
        }
        User runner = userService.requireActiveUser(runnerId);
        AuditDecision decision = contentAuditService.audit(
                request.getRunnerReply(), CoreConstants.FILTER_SCOPE_COMMENT, runner.getOpenId());
        if (decision.blocked() || decision.needReview()) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "回复内容涉嫌违规，提交失败");
        }
        ErrandReview patch = new ErrandReview();
        patch.setId(reviewId);
        patch.setRunnerReply(decision.text());
        patch.setRunnerRepliedAt(System.currentTimeMillis());
        // 条件更新兜底并发重复回复：runner_reply 已非空则放弃本次写入
        int rows = reviewMapper.update(patch, Wrappers.<ErrandReview>lambdaUpdate()
                .eq(ErrandReview::getId, reviewId)
                .isNull(ErrandReview::getRunnerReply));
        if (rows == 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "跑腿员仅可回复一次");
        }
        log.info("[REVIEW] 跑腿员回复 reviewId={} runner={}", reviewId, runnerId);
        return toVo(requireReview(reviewId), runnerId);
    }

    private List<String> parseImageUrls(String images) {
        if (!StringUtils.hasText(images)) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(images, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "评价图片格式不正确");
        }
    }

    @Override
    public PageResult<ErrandReviewVO> adminPage(AdminErrandReviewQuery query) {
        LambdaQueryWrapper<ErrandReview> wrapper = Wrappers.<ErrandReview>lambdaQuery()
                .eq(query.getId() != null, ErrandReview::getId, query.getId())
                .eq(query.getOrderId() != null, ErrandReview::getOrderId, query.getOrderId())
                .eq(query.getPublisherId() != null, ErrandReview::getPublisherId, query.getPublisherId())
                .eq(query.getRunnerId() != null, ErrandReview::getRunnerId, query.getRunnerId())
                .eq(StringUtils.hasText(query.getAuditStatus()), ErrandReview::getAuditStatus, query.getAuditStatus())
                .like(StringUtils.hasText(query.getKeyword()), ErrandReview::getContent, query.getKeyword())
                .orderByDesc(ErrandReview::getId);
        Page<ErrandReview> page = reviewMapper.selectPage(Page.of(query.getPage(), query.getSize()), wrapper);
        return PageResult.of(toVoList(page.getRecords()), page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public ErrandReview requireReview(Long reviewId) {
        ErrandReview review = reviewMapper.selectById(reviewId);
        if (review == null) {
            throw BizException.of(ResultCode.BIZ_REVIEW_NOT_FOUND);
        }
        return review;
    }

    @Override
    public ErrandReviewVO reviewByOrder(Long orderId) {
        ErrandReview review = reviewMapper.selectOne(Wrappers.<ErrandReview>lambdaQuery()
                .eq(ErrandReview::getOrderId, orderId));
        return review == null ? null : toVo(review, review.getPublisherId());
    }

    /* ================================================================ 内部方法 */

    private ErrandReviewVO toVo(ErrandReview review, Long viewerId) {
        ErrandReviewVO vo = ErrandReviewVO.of(review);
        Map<Long, UserBriefVO> pub = userService.briefMap(java.util.List.of(review.getPublisherId()));
        Map<Long, UserBriefVO> run = userService.briefMap(java.util.List.of(review.getRunnerId()));
        if (review.getPublisherId() != null) {
            vo.setPublisher(pub.get(review.getPublisherId()));
        }
        if (review.getRunnerId() != null) {
            vo.setRunner(run.get(review.getRunnerId()));
        }
        return vo;
    }

    private List<ErrandReviewVO> toVoList(List<ErrandReview> reviews) {
        if (reviews.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> pubIds = new LinkedHashSet<>();
        Set<Long> runIds = new LinkedHashSet<>();
        for (ErrandReview r : reviews) {
            if (r.getPublisherId() != null) {
                pubIds.add(r.getPublisherId());
            }
            if (r.getRunnerId() != null) {
                runIds.add(r.getRunnerId());
            }
        }
        Map<Long, UserBriefVO> pubMap = userService.briefMap(pubIds);
        Map<Long, UserBriefVO> runMap = userService.briefMap(runIds);
        List<ErrandReviewVO> list = new ArrayList<>(reviews.size());
        for (ErrandReview r : reviews) {
            ErrandReviewVO vo = ErrandReviewVO.of(r);
            if (r.getPublisherId() != null) {
                vo.setPublisher(pubMap.get(r.getPublisherId()));
            }
            if (r.getRunnerId() != null) {
                vo.setRunner(runMap.get(r.getRunnerId()));
            }
            list.add(vo);
        }
        return list;
    }
}
