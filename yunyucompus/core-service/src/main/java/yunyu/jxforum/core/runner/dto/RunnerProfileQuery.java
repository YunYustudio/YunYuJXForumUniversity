package yunyu.jxforum.core.runner.dto;

import lombok.Data;

import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 管理后台跑腿员分页查询。
 */
@Data
public class RunnerProfileQuery extends PageQuery {

    private String certifyStatus;

    private Long schoolId;

    private Long campusId;

    private String keyword;

    /** 用户 ID 精确筛选（下拉选跑腿员后按 ID 查询） */
    private Long userId;
}
