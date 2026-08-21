package yunyu.jxforum.core.report.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.core.report.dto.AdminReportHandleRequest;
import yunyu.jxforum.core.report.dto.AdminReportQuery;
import yunyu.jxforum.core.report.dto.ReportCreateRequest;
import yunyu.jxforum.core.report.vo.AdminReportVO;
import yunyu.jxforum.core.report.vo.ReportVO;
import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 举报服务（数据库设计文档 4.20，配合设计文档第六章内容治理）。
 */
public interface ReportService {

    /** 提交举报；同一用户对同一对象存在未闭环举报时抛 {@code BIZ_REPORT_DUPLICATED}。 */
    Long create(Long userId, ReportCreateRequest request);

    /** 我提交的举报。 */
    PageResult<ReportVO> mine(Long userId, PageQuery query);

    /** 我的举报详情（含被举报内容摘要、作者与被举报内容是否已下架）。 */
    ReportVO mineDetail(Long userId, Long reportId);

    /* ---------- 管理后台 ---------- */

    PageResult<AdminReportVO> adminPage(AdminReportQuery query);

    AdminReportVO adminDetail(Long reportId);

    /**
     * 处理举报：只改举报单状态，<b>不代为删除内容</b>。
     * <p>下架帖子/评论请分别走 {@code /adminapi/post/{id}/status} 与 {@code /adminapi/comment/{id}}，
     * 两件事分开才能各自留痕，也避免一个接口既判定又执行。
     */
    void adminHandle(Long adminId, Long reportId, AdminReportHandleRequest request);
}
