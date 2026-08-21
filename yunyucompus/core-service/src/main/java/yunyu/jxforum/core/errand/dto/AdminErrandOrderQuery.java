package yunyu.jxforum.core.errand.dto;

import lombok.Data;

import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 管理后台订单分页查询。
 */
@Data
public class AdminErrandOrderQuery extends PageQuery {

    private String status;

    private String paymentStatus;

    private Long schoolId;

    private Long campusId;

    private Long publisherId;

    private Long runnerId;

    private String keyword;

    /** 订单 ID 精确筛选（下拉选订单后按 ID 查询） */
    private Long id;
}
