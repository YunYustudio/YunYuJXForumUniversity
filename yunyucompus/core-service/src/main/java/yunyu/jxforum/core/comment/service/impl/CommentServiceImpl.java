package yunyu.jxforum.core.comment.service.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.comment.dto.AdminCommentQuery;
import yunyu.jxforum.core.comment.dto.CommentCreateRequest;
import yunyu.jxforum.core.comment.entity.Comment;
import yunyu.jxforum.core.comment.entity.CommentLike;
import yunyu.jxforum.core.comment.mapper.CommentLikeMapper;
import yunyu.jxforum.core.comment.mapper.CommentMapper;
import yunyu.jxforum.core.comment.service.CommentService;
import yunyu.jxforum.core.comment.vo.AdminCommentVO;
import yunyu.jxforum.core.comment.vo.CommentVO;
import yunyu.jxforum.core.comment.vo.MyCommentVO;
import yunyu.jxforum.core.content.service.AuditDecision;
import yunyu.jxforum.core.content.service.ContentAuditService;
import yunyu.jxforum.core.post.entity.Post;
import yunyu.jxforum.core.post.service.PostService;
import yunyu.jxforum.core.social.service.SocialService;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.support.event.DomainEventPublisher;
import yunyu.jxforum.core.user.entity.User;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 评论服务实现（设计文档 3.2）。
 *
 * <p><b>四个关键取舍</b>：
 * <ol>
 *   <li><b>层级只有两层</b>：{@code root_id} 恒指向一级评论，再深的回复也挂在同一个 root 下，
 *       靠 {@code reply_to_user_id} 渲染「回复 @某人」。递归树在小程序上既难渲染也难分页。</li>
 *   <li><b>删除只改 {@code status}，不写 {@code deleted_at}</b>：{@code deleted_at} 留给数据清理，
 *       内容态删除必须保留行，否则被举报内容一删就查无对证，后台无从复核。</li>
 *   <li><b>审核中（review）的评论只有作者自己看得见</b>，且不计入 {@code post.comment_count}、不发积分事件，
 *       避免用违规内容刷计数和积分。</li>
 *   <li><b>回复预览做一次批量扫描后内存分组</b>，不为每条一级评论各查一次（N+1）；
 *       精确回复数走一次 GROUP BY，预览取最新若干条。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    /** 每条一级评论在列表里预览几条楼中楼。 */
    private static final int REPLY_PREVIEW_SIZE = 3;
    /**
     * 预览批量扫描上限。
     * <p>MySQL 没有「每组取 N 条」的写法（窗口函数要写自定义 SQL，违反本项目 Mapper 只用 BaseMapper 的约定），
     * 这里改为一次取最新的若干条再内存分组。极端热评帖可能有个别 root 预览为空，
     * 前端点「查看全部回复」走 {@code /api/comment/{rootId}/replies} 翻页即可，回复总数始终精确。
     */
    private static final int REPLY_PREVIEW_SCAN = 200;

    private final CommentMapper commentMapper;
    private final CommentLikeMapper commentLikeMapper;
    private final PostService postService;
    private final UserService userService;
    private final SocialService socialService;
    private final ContentAuditService contentAuditService;
    private final DomainEventPublisher eventPublisher;

    /* ================================================================ 发评论 */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommentVO create(Long userId, Long postId, CommentCreateRequest request) {
        User author = userService.requireActiveUser(userId);
        Post post = postService.requireVisiblePost(postId);

        Comment parent = resolveParent(userId, postId, request.getParentId());

        AuditDecision decision = contentAuditService.audit(
                request.getContent(), CoreConstants.FILTER_SCOPE_COMMENT, author.getOpenId());
        if (decision.blocked()) {
            log.info("[COMMENT] 内容安全拦截 userId={} postId={} detail={}", userId, postId, decision.detail());
            throw BizException.of(ResultCode.BIZ_COMMENT_BLOCKED);
        }

        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setAuthorId(userId);
        comment.setContent(decision.text());
        comment.setLikeCount(0);
        comment.setStatus(CoreConstants.COMMENT_STATUS_ACTIVE);
        comment.setAuditStatus(decision.auditStatus());
        comment.setSourceSystem(CoreConstants.SOURCE_MINIAPP);
        if (parent != null) {
            // 二级及以下统一挂到同一个 root 上，parent_id 只用于「回复了谁」的语义
            comment.setParentId(parent.getId());
            comment.setRootId(parent.getRootId() == null ? parent.getId() : parent.getRootId());
            comment.setReplyToUserId(parent.getAuthorId());
        }
        commentMapper.insert(comment);

        boolean visible = CoreConstants.AUDIT_PASS.equals(comment.getAuditStatus());
        if (visible) {
            postService.syncCommentCount(postId, 1, comment.getCreatedAt());
            // actorName 由 core 带走：digital 是独立库，光有 authorId 拼不出「XXX 评论了你的帖子」
            eventPublisher.publish(CommonConstants.EVENT_COMMENT_CREATED, DomainEventPublisher.payload(
                    "commentId", comment.getId(),
                    "postId", postId,
                    "postAuthorId", post.getAuthorId(),
                    "authorId", userId,
                    "actorName", author.getNickname(),
                    "rootId", comment.getRootId(),
                    "replyToUserId", comment.getReplyToUserId()));
        }

        List<CommentVO> vos = toVoList(List.of(comment), userId);
        return vos.get(0);
    }

    /* ================================================================ 列表 */

    @Override
    public PageResult<CommentVO> listByPost(Long userId, Long postId, PageQuery query) {
        postService.requireVisiblePost(postId);
        Set<Long> invisible = socialService.invisibleUserIds(userId);

        LambdaQueryWrapper<Comment> wrapper = Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getPostId, postId)
                .isNull(Comment::getRootId)
                .notIn(!invisible.isEmpty(), Comment::getAuthorId, invisible)
                // 倒序：新增评论不会把已翻过的页往后挤，前端上拉加载不会出现重复条目
                .orderByDesc(Comment::getId);
        applyVisibility(wrapper, userId);
        Page<Comment> page = commentMapper.selectPage(Page.of(query.getPage(), query.getSize()), wrapper);

        List<CommentVO> roots = toVoList(page.getRecords(), userId);
        attachReplies(roots, userId, invisible);
        fillLikeFlags(userId, flatten(roots));
        return PageResult.of(roots, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public PageResult<CommentVO> replies(Long userId, Long rootId, PageQuery query) {
        Comment root = requireVisibleComment(rootId);
        // 允许前端传楼中楼 ID：归一到它所属的一级评论
        Long realRootId = root.getRootId() == null ? root.getId() : root.getRootId();
        Set<Long> invisible = socialService.invisibleUserIds(userId);

        LambdaQueryWrapper<Comment> wrapper = Wrappers.<Comment>lambdaQuery()
                .eq(Comment::getRootId, realRootId)
                .notIn(!invisible.isEmpty(), Comment::getAuthorId, invisible)
                // 楼中楼是对话，正序读才连贯
                .orderByAsc(Comment::getId);
        applyVisibility(wrapper, userId);
        Page<Comment> page = commentMapper.selectPage(Page.of(query.getPage(), query.getSize()), wrapper);

        List<CommentVO> list = toVoList(page.getRecords(), userId);
        fillLikeFlags(userId, list);
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public PageResult<MyCommentVO> myComments(Long userId, PageQuery query) {
        Page<Comment> page = commentMapper.selectPage(Page.of(query.getPage(), query.getSize()),
                Wrappers.<Comment>lambdaQuery()
                        .eq(Comment::getAuthorId, userId)
                        .eq(Comment::getStatus, CoreConstants.COMMENT_STATUS_ACTIVE)
                        .orderByDesc(Comment::getId));
        List<Comment> records = page.getRecords();
        if (records.isEmpty()) {
            return PageResult.empty();
        }
        List<Long> postIds = records.stream().map(Comment::getPostId).distinct().toList();
        Map<Long, Post> postMap = new HashMap<>(postIds.size());
        // listByIds 含已下架/已删除：标题补名不因帖子状态而丢，前端跳转由后端再次鉴权
        for (Post post : postService.listByIds(postIds)) {
            postMap.put(post.getId(), post);
        }
        List<MyCommentVO> list = records.stream().map(c -> {
            MyCommentVO vo = MyCommentVO.of(c);
            Post post = postMap.get(c.getPostId());
            vo.setPostTitle(post == null ? "（帖子已删除）" : post.getTitle());
            return vo;
        }).toList();
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    /* ================================================================ 删除 / 点赞 */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByAuthor(Long userId, Long commentId) {
        Comment comment = requireVisibleComment(commentId);
        if (!Objects.equals(comment.getAuthorId(), userId)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        removeCascade(comment, null, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleLike(Long userId, Long commentId, boolean like) {
        Comment comment = requireVisibleComment(commentId);
        if (like) {
            if (likeExists(commentId, userId)) {
                return true;
            }
            CommentLike entity = new CommentLike();
            entity.setCommentId(commentId);
            entity.setPostId(comment.getPostId());
            entity.setUserId(userId);
            try {
                commentLikeMapper.insert(entity);
            } catch (DuplicateKeyException e) {
                log.debug("[COMMENT] 重复点赞被唯一索引拦截 commentId={} userId={}", commentId, userId);
                return true;
            }
            increaseLikeCount(commentId, 1);
            return true;
        }

        int removed = commentLikeMapper.delete(Wrappers.<CommentLike>lambdaQuery()
                .eq(CommentLike::getCommentId, commentId)
                .eq(CommentLike::getUserId, userId));
        if (removed > 0) {
            increaseLikeCount(commentId, -1);
        }
        return false;
    }

    @Override
    public Comment requireVisibleComment(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || !CoreConstants.COMMENT_STATUS_ACTIVE.equals(comment.getStatus())) {
            throw BizException.of(ResultCode.BIZ_COMMENT_NOT_FOUND);
        }
        return comment;
    }

    @Override
    public List<Comment> listByIds(Collection<Long> commentIds) {
        return commentIds.isEmpty()
                ? List.of()
                : commentMapper.selectList(Wrappers.<Comment>lambdaQuery().in(Comment::getId, commentIds));
    }

    /* ================================================================ 管理后台 */

    @Override
    public PageResult<AdminCommentVO> adminPage(AdminCommentQuery query) {
        LambdaQueryWrapper<Comment> wrapper = Wrappers.<Comment>lambdaQuery()
                .eq(query.getId() != null, Comment::getId, query.getId())
                .like(StringUtils.hasText(query.getKeyword()), Comment::getContent, query.getKeyword())
                .eq(query.getPostId() != null, Comment::getPostId, query.getPostId())
                .eq(query.getAuthorId() != null, Comment::getAuthorId, query.getAuthorId())
                .eq(StringUtils.hasText(query.getStatus()), Comment::getStatus, query.getStatus())
                .eq(StringUtils.hasText(query.getAuditStatus()), Comment::getAuditStatus, query.getAuditStatus())
                .orderByDesc(Comment::getId);
        Page<Comment> page = commentMapper.selectPage(Page.of(query.getPage(), query.getSize()), wrapper);

        List<Comment> records = page.getRecords();
        Map<Long, UserBriefVO> authors = userService.briefMap(records.stream().map(Comment::getAuthorId).toList());
        List<AdminCommentVO> list = records.stream().map(c -> {
            AdminCommentVO vo = AdminCommentVO.of(c);
            vo.setAuthor(authors.get(c.getAuthorId()));
            return vo;
        }).toList();
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminDelete(Long adminId, Long commentId, String reason) {
        Comment comment = requireVisibleComment(commentId);
        removeCascade(comment, adminId, reason);
        log.info("[ADMIN] 删除评论 commentId={} postId={} adminId={} reason={}",
                commentId, comment.getPostId(), adminId, reason);

        // 只通知被删这一条的作者；连带删掉的楼中楼不逐条通知，否则一次操作能刷屏几十条
        // adminId 可能是 digital 后台账号（core 查不到昵称），由消费端回查 AdminUser 兜底
        eventPublisher.publish(CommonConstants.EVENT_COMMENT_DELETED, DomainEventPublisher.payload(
                "commentId", commentId,
                "postId", comment.getPostId(),
                "authorId", comment.getAuthorId(),
                "adminId", adminId,
                "reason", reason));
    }

    /* ================================================================ 内部方法 */

    /** 校验并返回父评论；{@code parentId} 为空表示发一级评论。 */
    private Comment resolveParent(Long userId, Long postId, Long parentId) {
        if (parentId == null) {
            return null;
        }
        Comment parent = requireVisibleComment(parentId);
        if (!Objects.equals(parent.getPostId(), postId)) {
            // 前端传错层级会造成孤儿数据，这里直接拒绝而不是「就近纠正」
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "被回复的评论不属于该帖子");
        }
        if (socialService.blockedBetween(userId, parent.getAuthorId())) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        return parent;
    }

    /**
     * 内容态删除：一级评论连带其下楼中楼一起删，并按「实际可见过的条数」回退帖子评论数。
     * <p>只把 {@code status} 改成 deleted，不写 {@code deleted_at}——保留行供后台复核举报。
     */
    private void removeCascade(Comment comment, Long adminId, String reason) {
        List<Long> ids = new ArrayList<>();
        ids.add(comment.getId());
        int visibleCount = CoreConstants.AUDIT_PASS.equals(comment.getAuditStatus()) ? 1 : 0;

        if (comment.getRootId() == null) {
            List<Comment> children = commentMapper.selectList(Wrappers.<Comment>lambdaQuery()
                    .eq(Comment::getRootId, comment.getId())
                    .eq(Comment::getStatus, CoreConstants.COMMENT_STATUS_ACTIVE));
            for (Comment child : children) {
                ids.add(child.getId());
                if (CoreConstants.AUDIT_PASS.equals(child.getAuditStatus())) {
                    visibleCount++;
                }
            }
        }

        commentMapper.update(null, Wrappers.<Comment>lambdaUpdate()
                .set(Comment::getStatus, CoreConstants.COMMENT_STATUS_DELETED)
                .set(adminId != null, Comment::getModeratedBy, adminId)
                .set(StringUtils.hasText(reason), Comment::getModerationReason, reason)
                .set(Comment::getUpdatedAt, System.currentTimeMillis())
                .in(Comment::getId, ids));
        // 点赞行没有保留价值，物理清掉，免得唯一索引里留一堆指向已删评论的死行
        commentLikeMapper.delete(Wrappers.<CommentLike>lambdaQuery().in(CommentLike::getCommentId, ids));

        if (visibleCount > 0) {
            postService.syncCommentCount(comment.getPostId(), -visibleCount, null);
        }
    }

    /** 可见性条件：active + （审核通过 或 是我自己发的）。 */
    private void applyVisibility(LambdaQueryWrapper<Comment> wrapper, Long userId) {
        wrapper.eq(Comment::getStatus, CoreConstants.COMMENT_STATUS_ACTIVE)
                .and(w -> w.eq(Comment::getAuditStatus, CoreConstants.AUDIT_PASS)
                        .or(userId != null, o -> o.eq(Comment::getAuthorId, userId)));
    }

    /** 评论 → VO，批量回填作者与被回复人摘要（一次 briefMap，防 N+1）。 */
    private List<CommentVO> toVoList(List<Comment> comments, Long userId) {
        if (comments.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> userIds = new LinkedHashSet<>();
        for (Comment c : comments) {
            userIds.add(c.getAuthorId());
            if (c.getReplyToUserId() != null) {
                userIds.add(c.getReplyToUserId());
            }
        }
        Map<Long, UserBriefVO> briefs = userService.briefMap(userIds);

        List<CommentVO> list = new ArrayList<>(comments.size());
        for (Comment c : comments) {
            CommentVO vo = CommentVO.of(c);
            vo.setAuthor(briefs.get(c.getAuthorId()));
            if (c.getReplyToUserId() != null) {
                vo.setReplyToUser(briefs.get(c.getReplyToUserId()));
            }
            vo.setOwner(userId != null && Objects.equals(c.getAuthorId(), userId));
            vo.setAuditing(CoreConstants.AUDIT_REVIEW.equals(c.getAuditStatus()));
            list.add(vo);
        }
        return list;
    }

    /** 给一级评论挂上回复预览与精确回复总数。 */
    private void attachReplies(List<CommentVO> roots, Long userId, Set<Long> invisible) {
        if (roots.isEmpty()) {
            return;
        }
        List<Long> rootIds = roots.stream().map(CommentVO::getId).toList();
        Map<Long, Integer> counts = replyCountMap(rootIds, invisible, userId);
        Map<Long, List<Comment>> previews = replyPreviewMap(rootIds, invisible, userId);
        for (CommentVO root : roots) {
            root.setReplyCount(counts.getOrDefault(root.getId(), 0));
            List<Comment> preview = previews.get(root.getId());
            root.setReplies(preview == null ? List.of() : toVoList(preview, userId));
        }
    }

    /** 一次 GROUP BY 拿到每个 root 的精确回复数。 */
    private Map<Long, Integer> replyCountMap(List<Long> rootIds, Set<Long> invisible, Long userId) {
        QueryWrapper<Comment> wrapper = Wrappers.<Comment>query()
                .select("root_id AS rootId", "COUNT(1) AS cnt")
                .in("root_id", rootIds)
                .eq("status", CoreConstants.COMMENT_STATUS_ACTIVE)
                .groupBy("root_id");
        if (!invisible.isEmpty()) {
            wrapper.notIn("author_id", invisible);
        }
        if (userId == null) {
            wrapper.eq("audit_status", CoreConstants.AUDIT_PASS);
        } else {
            wrapper.and(w -> w.eq("audit_status", CoreConstants.AUDIT_PASS).or().eq("author_id", userId));
        }

        Map<Long, Integer> result = new HashMap<>();
        for (Map<String, Object> row : commentMapper.selectMaps(wrapper)) {
            Object rootId = pick(row, "rootId");
            Object cnt = pick(row, "cnt");
            if (rootId instanceof Number r && cnt instanceof Number c) {
                result.put(r.longValue(), c.intValue());
            }
        }
        return result;
    }

    /** 批量取回复预览：一次扫最新若干条后内存分组，避免逐条 root 查询。 */
    private Map<Long, List<Comment>> replyPreviewMap(List<Long> rootIds, Set<Long> invisible, Long userId) {
        LambdaQueryWrapper<Comment> wrapper = Wrappers.<Comment>lambdaQuery()
                .in(Comment::getRootId, rootIds)
                .notIn(!invisible.isEmpty(), Comment::getAuthorId, invisible);
        applyVisibility(wrapper, userId);
        wrapper.orderByDesc(Comment::getId).last("LIMIT " + REPLY_PREVIEW_SCAN);

        Map<Long, List<Comment>> grouped = new HashMap<>();
        for (Comment c : commentMapper.selectList(wrapper)) {
            List<Comment> bucket = grouped.computeIfAbsent(c.getRootId(), k -> new ArrayList<>());
            if (bucket.size() < REPLY_PREVIEW_SIZE) {
                bucket.add(c);
            }
        }
        // 上面按 id 倒序取的是「最新 N 条」，展示时翻回正序，读起来才是对话顺序
        grouped.values().forEach(Collections::reverse);
        return grouped;
    }

    /** 一级评论 + 其预览回复摊平，供一次性回填点赞状态。 */
    private List<CommentVO> flatten(List<CommentVO> roots) {
        List<CommentVO> all = new ArrayList<>(roots);
        for (CommentVO root : roots) {
            if (root.getReplies() != null) {
                all.addAll(root.getReplies());
            }
        }
        return all;
    }

    /** 批量回填当前用户的点赞状态（一条 IN 查询）。 */
    private void fillLikeFlags(Long userId, List<CommentVO> list) {
        if (userId == null || list.isEmpty()) {
            return;
        }
        List<Long> commentIds = list.stream().map(CommentVO::getId).toList();
        Set<Long> liked = idSet(commentLikeMapper.selectList(Wrappers.<CommentLike>lambdaQuery()
                .select(CommentLike::getCommentId)
                .eq(CommentLike::getUserId, userId)
                .in(CommentLike::getCommentId, commentIds)).stream().map(CommentLike::getCommentId).toList());
        for (CommentVO vo : list) {
            vo.setLiked(liked.contains(vo.getId()));
        }
    }

    private Set<Long> idSet(Collection<Long> ids) {
        return ids.isEmpty() ? Collections.emptySet() : new HashSet<>(ids);
    }

    private boolean likeExists(Long commentId, Long userId) {
        return commentLikeMapper.selectCount(Wrappers.<CommentLike>lambdaQuery()
                .eq(CommentLike::getCommentId, commentId)
                .eq(CommentLike::getUserId, userId)) > 0;
    }

    /** 点赞数原子增减（计数器场景，允许 setSql）。 */
    private void increaseLikeCount(Long commentId, int delta) {
        String expression = delta >= 0
                ? "like_count = like_count + " + delta
                : "like_count = GREATEST(like_count - " + Math.abs(delta) + ", 0)";
        commentMapper.update(null, Wrappers.<Comment>lambdaUpdate()
                .setSql(expression)
                .set(Comment::getUpdatedAt, System.currentTimeMillis())
                .eq(Comment::getId, commentId));
    }

    /** 聚合查询返回的 Map key 大小写受驱动影响，这里做一次容错取值。 */
    private Object pick(Map<String, Object> row, String key) {
        Object value = row.get(key);
        if (value != null) {
            return value;
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
