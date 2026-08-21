package yunyu.jxforum.core.errand.review.dto;

import lombok.Data;

import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 管理后台评价分页查询。
 */
@Data
public class AdminErrandReviewQuery extends PageQuery {

    private Long id;

    private Long orderId;

    private Long publisherId;

    private Long runnerId;

    private String auditStatus;

    private String keyword;
}
