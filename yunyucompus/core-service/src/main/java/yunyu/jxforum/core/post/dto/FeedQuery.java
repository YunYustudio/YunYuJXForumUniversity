package yunyu.jxforum.core.post.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 信息流查询入参（设计文档 3.1：{@code GET /api/feed?schoolId=&campusId=}）。
 * <p>命中索引 {@code idx_school_campus_status}。
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "信息流查询入参")
public class FeedQuery extends PageQuery {

    @Schema(description = "学校ID；不传则用当前用户所在学校")
    private Long schoolId;

    @Schema(description = "校区ID；不传则用当前用户所在校区")
    private Long campusId;

    @Schema(description = "板块ID，可空")
    private Long boardId;

    /** 缓存 Key 的一部分，保证不同过滤条件不串数据。 */
    public String cacheDiscriminator() {
        return schoolId + ":" + boardId + ":" + getSize();
    }
}
