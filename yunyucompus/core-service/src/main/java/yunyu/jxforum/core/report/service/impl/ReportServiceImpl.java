package yunyu.jxforum.core.report.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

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
import yunyu.jxforum.core.comment.entity.Comment;
import yunyu.jxforum.core.comment.service.CommentService;
import yunyu.jxforum.core.post.entity.Post;
import yunyu.jxforum.core.post.service.PostService;
import yunyu.jxforum.core.report.dto.AdminReportHandleRequest;
import yunyu.jxforum.core.report.dto.AdminReportQuery;
import yunyu.jxforum.core.report.dto.ReportCreateRequest;
import yunyu.jxforum.core.report.entity.Report;
import yunyu.jxforum.core.report.mapper.ReportMapper;
import yunyu.jxforum.core.report.service.ReportService;
import yunyu.jxforum.core.report.vo.AdminReportVO;
import yunyu.jxforum.core.report.vo.ReportVO;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.support.event.DomainEventPublisher;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 举报服务实现。
 *
 * <p><b>三个关键取舍</b>：
 * <ol>
 *   <li><b>「未闭环」才算重复</b>：同一用户对同一对象只要还有 pending/processing 的单子就不让再提；
 *       已 resolved/rejected 的历史单不拦——内容后续又违规了，用户得能再举报。</li>
 *   <li><b>处理举报不代为删内容</b>：举报单只负责「判定」，下架动作走帖子/评论各自的后台接口，
 *       两边各自留痕，避免一个接口既判定又执行、出了问题查不清是谁下的手。</li>
 *   <li><b>后台列表直接带被举报内容摘要</b>：按 target_type 分两次批量查（post / comment），
 *       不逐条查详情，也不跨库 join。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    /** 后台可写入的处理结果白名单：pending 是初始态，不允许回退。 */
    private static final Set<String> HANDLE_STATUS = Set.of(
            CoreConstants.REPORT_STATUS_PROCESSING,
            CoreConstants.REPORT_STATUS_RESOLVED,
            CoreConstants.REPORT_STATUS_REJECTED);
    /** 未闭环状态：命中即视为重复举报。 */
    private static final Set<String> OPEN_STATUS = Set.of(
            CoreConstants.REPORT_STATUS_PENDING,
            CoreConstants.REPORT_STATUS_PROCESSING);
    private static final int SUMMARY_LENGTH = 80;

    private final ReportMapper reportMapper;
    private final PostService postService;
    private final CommentService commentService;
    private final UserService userService;
    private final DomainEventPublisher eventPublisher;

    /* ================================================================ C 端 */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(Long userId, ReportCreateRequest request) {
        String targetType = request.getTargetType();
        if (!CoreConstants.REPORT_TARGET_POST.equals(targetType)
                && !CoreConstants.REPORT_TARGET_COMMENT.equals(targetType)) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "不支持的举报对象类型：" + targetType);
        }
        if (!CoreConstants.REPORT_REASONS.contains(request.getReason())) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "不支持的举报原因：" + request.getReason());
        }
        userService.requireActiveUser(userId);

        Long targetAuthorId = requireTargetAuthor(targetType, request.getTargetId());
        if (Objects.equals(targetAuthorId, userId)) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "不能举报自己发布的内容");
        }
        if (openReportExists(userId, targetType, request.getTargetId())) {
            throw BizException.of(ResultCode.BIZ_REPORT_DUPLICATED);
        }

        Report report = new Report();
        report.setReporterId(userId);
        report.setTargetType(targetType);
        report.setTargetId(request.getTargetId());
        report.setReason(request.getReason());
        report.setDescription(request.getDescription());
        report.setStatus(CoreConstants.REPORT_STATUS_PENDING);
        reportMapper.insert(report);

        log.info("[REPORT] 新举报 reportId={} reporter={} target={}:{} reason={}",
                report.getId(), userId, targetType, request.getTargetId(), request.getReason());
        return report.getId();
    }

    @Override
    public PageResult<ReportVO> mine(Long userId, PageQuery query) {
        Page<Report> page = reportMapper.selectPage(Page.of(query.getPage(), query.getSize()),
                Wrappers.<Report>lambdaQuery()
                        .eq(Report::getReporterId, userId)
                        .orderByDesc(Report::getId));
        List<ReportVO> list = page.getRecords().stream().map(ReportVO::of).toList();
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public ReportVO mineDetail(Long userId, Long reportId) {
        Report report = requireReport(reportId);
        if (!Objects.equals(report.getReporterId(), userId)) {
            throw BizException.of(ResultCode.BIZ_REPORT_NOT_FOUND);
        }
        ReportVO vo = ReportVO.of(report);
        fillTarget(vo, report);
        return vo;
    }

    /** 单条填充被举报内容摘要与作者信息（同后台列表的展示口径）。 */
    private void fillTarget(ReportVO vo, Report report) {
        String summary = null;
        Long authorId = null;
        boolean removed = false;
        if (CoreConstants.REPORT_TARGET_POST.equals(report.getTargetType())) {
            Post post = postService.listByIds(List.of(report.getTargetId())).stream().findFirst().orElse(null);
            if (post != null) {
                summary = summarize(post.getTitle());
                authorId = post.getAuthorId();
                removed = !CoreConstants.POST_STATUS_PUBLISHED.equals(post.getStatus());
            } else {
                removed = true;
            }
        } else {
            Comment comment = commentService.listByIds(List.of(report.getTargetId())).stream().findFirst().orElse(null);
            if (comment != null) {
                summary = summarize(comment.getContent());
                authorId = comment.getAuthorId();
                removed = !CoreConstants.COMMENT_STATUS_ACTIVE.equals(comment.getStatus());
            } else {
                removed = true;
            }
        }
        vo.setTargetSummary(summary);
        vo.setTargetAuthorId(authorId);
        vo.setTargetRemoved(removed);
        if (authorId != null) {
            UserBriefVO author = userService.briefMap(Set.of(authorId)).get(authorId);
            if (author != null) {
                vo.setTargetAuthorName(author.getNickname());
            }
        }
    }

    /* ================================================================ 管理后台 */

    @Override
    public PageResult<AdminReportVO> adminPage(AdminReportQuery query) {
        LambdaQueryWrapper<Report> wrapper = Wrappers.<Report>lambdaQuery()
                .eq(StringUtils.hasText(query.getStatus()), Report::getStatus, query.getStatus())
                .eq(StringUtils.hasText(query.getTargetType()), Report::getTargetType, query.getTargetType())
                .eq(query.getTargetId() != null, Report::getTargetId, query.getTargetId())
                .eq(query.getReporterId() != null, Report::getReporterId, query.getReporterId())
                .eq(StringUtils.hasText(query.getReason()), Report::getReason, query.getReason())
                // 待处理优先：pending < processing < rejected < resolved 恰好是字母序，省一个 CASE WHEN
                .orderByAsc(Report::getStatus)
                .orderByDesc(Report::getId);
        Page<Report> page = reportMapper.selectPage(Page.of(query.getPage(), query.getSize()), wrapper);

        List<AdminReportVO> list = toAdminVoList(page.getRecords());
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public AdminReportVO adminDetail(Long reportId) {
        Report report = requireReport(reportId);
        return toAdminVoList(List.of(report)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminHandle(Long adminId, Long reportId, AdminReportHandleRequest request) {
        if (!HANDLE_STATUS.contains(request.getStatus())) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "不支持的处理结果：" + request.getStatus());
        }
        Report report = requireReport(reportId);

        Report patch = new Report();
        patch.setId(reportId);
        patch.setStatus(request.getStatus());
        patch.setHandledBy(adminId);
        patch.setHandledAt(System.currentTimeMillis());
        patch.setHandleNote(request.getHandleNote());
        reportMapper.updateById(patch);

        log.info("[ADMIN] 处理举报 reportId={} {} -> {} adminId={} note={}",
                reportId, report.getStatus(), request.getStatus(), adminId, request.getHandleNote());

        // 已闭环才通知举报人；processing 只是内部流转，没必要打扰用户
        if (!CoreConstants.REPORT_STATUS_PROCESSING.equals(request.getStatus())) {
            eventPublisher.publish(CommonConstants.EVENT_REPORT_HANDLED, DomainEventPublisher.payload(
                    "reportId", reportId,
                    "reporterId", report.getReporterId(),
                    "targetType", report.getTargetType(),
                    "targetId", report.getTargetId(),
                    "status", request.getStatus(),
                    "handleNote", request.getHandleNote(),
                    "adminId", adminId,
                    // result 是给用户看的最终文案，在这里拼好——消费端不该反过来理解 core 的状态机
                    "result", handleResultText(request.getStatus(), request.getHandleNote())));
        }
    }

    /* ================================================================ 内部方法 */

    /** 举报处理结果的用户可读文案（进通知内容）。 */
    private String handleResultText(String status, String handleNote) {
        String base = switch (status) {
            case CoreConstants.REPORT_STATUS_RESOLVED -> "你的举报已核实处理，感谢你维护社区环境";
            case CoreConstants.REPORT_STATUS_REJECTED -> "你的举报经核查未发现违规，已关闭";
            default -> "你的举报已处理";
        };
        return StringUtils.hasText(handleNote) ? base + "：" + handleNote : base;
    }

    private Report requireReport(Long reportId) {
        Report report = reportMapper.selectById(reportId);
        if (report == null) {
            throw BizException.of(ResultCode.BIZ_REPORT_NOT_FOUND);
        }
        return report;
    }

    /** 校验被举报对象存在且当前可见，返回其作者 ID。 */
    private Long requireTargetAuthor(String targetType, Long targetId) {
        if (CoreConstants.REPORT_TARGET_POST.equals(targetType)) {
            return postService.requireVisiblePost(targetId).getAuthorId();
        }
        return commentService.requireVisibleComment(targetId).getAuthorId();
    }

    private boolean openReportExists(Long userId, String targetType, Long targetId) {
        return reportMapper.selectCount(Wrappers.<Report>lambdaQuery()
                .eq(Report::getReporterId, userId)
                .eq(Report::getTargetType, targetType)
                .eq(Report::getTargetId, targetId)
                .in(Report::getStatus, OPEN_STATUS)) > 0;
    }

    /** 批量组装后台视图：举报人摘要 + 被举报内容摘要各一次批量查询。 */
    private List<AdminReportVO> toAdminVoList(List<Report> reports) {
        if (reports.isEmpty()) {
            return List.of();
        }
        Set<Long> reporterIds = new LinkedHashSet<>();
        Set<Long> postIds = new LinkedHashSet<>();
        Set<Long> commentIds = new LinkedHashSet<>();
        for (Report report : reports) {
            reporterIds.add(report.getReporterId());
            if (CoreConstants.REPORT_TARGET_POST.equals(report.getTargetType())) {
                postIds.add(report.getTargetId());
            } else {
                commentIds.add(report.getTargetId());
            }
        }

        Map<Long, UserBriefVO> reporters = userService.briefMap(reporterIds);
        Map<Long, Post> posts = new HashMap<>();
        postService.listByIds(postIds).forEach(p -> posts.put(p.getId(), p));
        Map<Long, Comment> comments = new HashMap<>();
        commentService.listByIds(commentIds).forEach(c -> comments.put(c.getId(), c));

        List<AdminReportVO> list = new ArrayList<>(reports.size());
        for (Report report : reports) {
            AdminReportVO vo = AdminReportVO.of(report);
            vo.setReporter(reporters.get(report.getReporterId()));
            if (CoreConstants.REPORT_TARGET_POST.equals(report.getTargetType())) {
                Post post = posts.get(report.getTargetId());
                if (post != null) {
                    vo.setTargetSummary(summarize(post.getTitle()));
                    vo.setTargetAuthorId(post.getAuthorId());
                    vo.setTargetRemoved(!CoreConstants.POST_STATUS_PUBLISHED.equals(post.getStatus()));
                } else {
                    vo.setTargetRemoved(true);
                }
            } else {
                Comment comment = comments.get(report.getTargetId());
                if (comment != null) {
                    vo.setTargetSummary(summarize(comment.getContent()));
                    vo.setTargetAuthorId(comment.getAuthorId());
                    vo.setTargetRemoved(!CoreConstants.COMMENT_STATUS_ACTIVE.equals(comment.getStatus()));
                } else {
                    vo.setTargetRemoved(true);
                }
            }
            list.add(vo);
        }
        return list;
    }

    private String summarize(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        return text.length() <= SUMMARY_LENGTH ? text : text.substring(0, SUMMARY_LENGTH) + "...";
    }
}
