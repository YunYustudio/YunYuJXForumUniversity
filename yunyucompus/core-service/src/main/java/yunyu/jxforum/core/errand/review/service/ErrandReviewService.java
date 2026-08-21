package yunyu.jxforum.core.errand.review.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.core.errand.review.dto.AdminErrandReviewQuery;
import yunyu.jxforum.core.errand.review.dto.ErrandReviewCreateRequest;
import yunyu.jxforum.core.errand.review.dto.ErrandReviewReplyRequest;
import yunyu.jxforum.core.errand.review.entity.ErrandReview;
import yunyu.jxforum.core.errand.review.vo.ErrandReviewVO;

/**
 * 跑腿评价服务（设计文档 4.2）。每订单一条；内容走内容安全审核；跑腿员回复一次。
 */
public interface ErrandReviewService {

    /** 评价已完成订单（仅发单人，每订单一条）。 */
    ErrandReviewVO create(Long userId, Long orderId, ErrandReviewCreateRequest request);

    /** 跑腿员回复（仅一次）。 */
    ErrandReviewVO reply(Long runnerId, Long reviewId, ErrandReviewReplyRequest request);

    /** 管理后台分页。 */
    PageResult<ErrandReviewVO> adminPage(AdminErrandReviewQuery query);

    /** 取评价，不存在抛 BIZ_REVIEW_NOT_FOUND。 */
    ErrandReview requireReview(Long reviewId);

    /** 按订单取评价（订单详情内嵌用），无评价返回 null。 */
    ErrandReviewVO reviewByOrder(Long orderId);
}
