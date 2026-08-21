package yunyu.jxforum.core.errand.dto;

import lombok.Data;

import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 跑腿大厅分页查询（设计文档 4.1 GET /api/errand/feed）。
 */
@Data
public class ErrandOrderQuery extends PageQuery {

    private Long schoolId;

    private Long campusId;

    private String keyword;
}
