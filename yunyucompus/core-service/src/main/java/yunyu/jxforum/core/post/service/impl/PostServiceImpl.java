package yunyu.jxforum.core.post.service.impl;

import java.time.Duration;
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
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.common.util.RedisKeys;
import yunyu.jxforum.core.board.service.BoardService;
import yunyu.jxforum.core.content.service.AuditDecision;
import yunyu.jxforum.core.content.service.ContentAuditService;
import yunyu.jxforum.core.post.dto.AdminPostFlagRequest;
import yunyu.jxforum.core.post.dto.AdminPostQuery;
import yunyu.jxforum.core.post.dto.FeedQuery;
import yunyu.jxforum.core.post.dto.PostCreateRequest;
import yunyu.jxforum.core.post.entity.Post;
import yunyu.jxforum.core.post.entity.PostFavorite;
import yunyu.jxforum.core.post.entity.PostLike;
import yunyu.jxforum.core.post.mapper.PostFavoriteMapper;
import yunyu.jxforum.core.post.mapper.PostLikeMapper;
import yunyu.jxforum.core.post.mapper.PostMapper;
import yunyu.jxforum.core.post.service.PostService;
import yunyu.jxforum.core.post.service.ViewHistoryService;
import yunyu.jxforum.core.post.vo.AdminPostVO;
import yunyu.jxforum.core.post.vo.PostDetailVO;
import yunyu.jxforum.core.post.vo.PostPublishVO;
import yunyu.jxforum.core.post.vo.PostVO;
import yunyu.jxforum.core.social.service.SocialService;
import yunyu.jxforum.core.support.api.PageQuery;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.support.event.DomainEventPublisher;
import yunyu.jxforum.core.support.service.UgcImageRegistry;
import yunyu.jxforum.core.user.entity.User;
import yunyu.jxforum.core.user.service.UserLocation;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 帖子服务实现（设计文档 3.1）。
 *
 * <p><b>三个关键取舍</b>：
 * <ol>
 *   <li><b>计数字段一律 SQL 原子自增</b>，绝不「查出来 +1 再 update」——那在并发下必丢更新；
 *       递减用 {@code GREATEST(x-1, 0)} 兜底，防止脏数据把计数减成负数。</li>
 *   <li><b>信息流缓存只缓存与用户无关的公共部分</b>（帖子本体 + 作者摘要），
 *       拉黑过滤、点赞/收藏状态在读缓存之后按当前用户回填。否则缓存要按用户维度切分，命中率归零。</li>
 *   <li><b>缓存失效用版本号而非删 Key</b>：发帖/删帖 INCR {@code feed:ver:{campusId}}，
 *       旧 Key 立刻不再被读到并靠 TTL 自然回收，避免线上 {@code KEYS}/{@code SCAN} 扫前缀。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PostServiceImpl implements PostService {

    private static final int FLAG_ON = 1;
    private static final int FLAG_OFF = 0;
    /** 后台可写入的帖子状态白名单。 */
    private static final Set<String> ADMIN_STATUS = Set.of(
            CoreConstants.POST_STATUS_PUBLISHED,
            CoreConstants.POST_STATUS_PENDING,
            CoreConstants.POST_STATUS_BLOCKED,
            CoreConstants.POST_STATUS_DELETED);

    private final PostMapper postMapper;
    private final PostLikeMapper postLikeMapper;
    private final PostFavoriteMapper postFavoriteMapper;
    private final UserService userService;
    private final SocialService socialService;
    private final BoardService boardService;
    private final ContentAuditService contentAuditService;
    private final DomainEventPublisher eventPublisher;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final ViewHistoryService viewHistoryService;
    private final UgcImageRegistry ugcImageRegistry;

    /* ================================================================ 发帖 */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PostPublishVO publish(Long userId, PostCreateRequest request) {
        User author = userService.requireActiveUser(userId);
        boardService.checkPostable(request.getBoardId());
        ugcImageRegistry.requireApproved(userId, request.getImages());

        // 标题与正文分开送检：命中「替换」动作时才能把脱敏后的文本分别写回各自字段，
        // 拼在一起检测就没法还原了。
        AuditDecision titleDecision =
                contentAuditService.audit(request.getTitle(), CoreConstants.FILTER_SCOPE_POST, author.getOpenId());
        AuditDecision contentDecision =
                contentAuditService.audit(request.getContent(), CoreConstants.FILTER_SCOPE_POST, author.getOpenId());
        AuditDecision merged = worst(titleDecision, contentDecision);
        if (merged.blocked()) {
            log.info("[POST] 内容安全拦截 userId={} detail={}", userId, merged.detail());
            throw BizException.of(ResultCode.BIZ_POST_BLOCKED);
        }

        UserLocation location = userService.locationOf(userId);
        Post post = new Post();
        post.setBoardId(request.getBoardId());
        post.setAuthorId(userId);
        post.setSchoolId(location.schoolId());
        post.setCampusId(location.campusId());
        post.setTitle(titleDecision.text());
        post.setContent(contentDecision.text());
        post.setImages(request.getImages());
        post.setContactType(request.getContactType());
        post.setContactValue(request.getContactValue());
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setViewCount(0);
        post.setStatus(merged.postStatus());
        post.setPinned(FLAG_OFF);
        post.setFeatured(FLAG_OFF);
        post.setTrending(FLAG_OFF);
        post.setAuditStatus(merged.auditStatus());
        post.setAuditDetail(merged.detail());
        post.setWecomPushed(FLAG_OFF);
        post.setSourceSystem(CoreConstants.SOURCE_MINIAPP);
        postMapper.insert(post);

        if (CoreConstants.POST_STATUS_PUBLISHED.equals(post.getStatus())) {
            bumpFeedVersion(post.getCampusId());
            // digital 侧消费该事件发积分 / 触发企微推送；发布失败不影响发帖（见 DomainEventPublisher）
            eventPublisher.publish(CommonConstants.EVENT_POST_PUBLISHED, DomainEventPublisher.payload(
                    "postId", post.getId(),
                    "authorId", userId,
                    "schoolId", post.getSchoolId(),
                    "campusId", post.getCampusId(),
                    "boardId", post.getBoardId(),
                    "title", post.getTitle()));
            return PostPublishVO.of(post.getId(), post.getStatus(), post.getAuditStatus(), "发布成功");
        }
        return PostPublishVO.of(post.getId(), post.getStatus(), post.getAuditStatus(),
                "内容需人工复核，通过后将自动展示");
    }

    /* ================================================================ 信息流 */

    @Override
    public PageResult<PostVO> feed(Long userId, FeedQuery query) {
        Long schoolId = query.getSchoolId();
        Long campusId = query.getCampusId();
        if (schoolId == null && campusId == null && userId != null) {
            UserLocation location = userService.locationOf(userId);
            schoolId = location.schoolId();
            campusId = location.campusId();
        }

        PageResult<PostVO> shared = loadFeedFromCache(campusId, query, schoolId);
        if (shared == null) {
            shared = queryFeed(schoolId, campusId, query);
            saveFeedToCache(campusId, query, schoolId, shared);
        }
        // 缓存里是「所有人看到的同一份」，这里再按当前用户做个性化：拉黑过滤 + 点赞收藏状态
        List<PostVO> visible = filterInvisible(userId, shared.getList());
        fillUserFlags(userId, visible);
        return new PageResult<>(visible, shared.getTotal(), shared.isHasMore());
    }

    @Override
    public PageResult<PostVO> search(Long userId, String keyword, PageQuery query) {
        String q = keyword == null ? "" : keyword.trim();
        if (!StringUtils.hasText(q)) {
            return PageResult.of(List.of(), 0, query.getPage(), query.getSize());
        }
        String like = "%" + q + "%";
        Page<Post> page = postMapper.selectPage(Page.of(query.getPage(), query.getSize()),
                Wrappers.<Post>lambdaQuery().eq(Post::getStatus, CoreConstants.POST_STATUS_PUBLISHED)
                        .and(w -> w.like(Post::getTitle, like).or().like(Post::getContent, like))
                        .orderByDesc(Post::getPinned).orderByDesc(Post::getId));
        List<PostVO> list = toVoList(page.getRecords());
        fillUserFlags(userId, list);
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public List<PostVO> trending(Long userId, Long campusId, int limit) {
        int size = Math.min(Math.max(limit, 1), CoreConstants.TRENDING_MAX_LIMIT);
        Long scope = campusId;
        if (scope == null && userId != null) {
            scope = userService.currentCampusId(userId);
        }

        String cacheKey = RedisKeys.trending(scope, size);
        List<PostVO> shared = readJson(cacheKey, new TypeReference<List<PostVO>>() {
        });
        if (shared == null) {
            long since = System.currentTimeMillis() - CoreConstants.TRENDING_WINDOW_MILLIS;
            List<Post> posts = postMapper.selectList(Wrappers.<Post>lambdaQuery()
                    .eq(Post::getStatus, CoreConstants.POST_STATUS_PUBLISHED)
                    .ge(Post::getCreatedAt, since)
                    .eq(scope != null, Post::getCampusId, scope)
                    .orderByDesc(Post::getHotScore)
                    .orderByDesc(Post::getCreatedAt)
                    .last("LIMIT " + size));
            shared = toVoList(posts);
            writeJson(cacheKey, shared, CoreConstants.TTL_TRENDING_SECONDS);
        }
        List<PostVO> visible = filterInvisible(userId, shared);
        fillUserFlags(userId, visible);
        return visible;
    }

    /* ================================================================ 详情 */

    @Override
    public PostDetailVO detail(Long userId, Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw BizException.of(ResultCode.BIZ_POST_NOT_FOUND);
        }
        boolean owner = Objects.equals(post.getAuthorId(), userId);
        // 非发布态只有作者本人能看（后台走 /api/admin 通道，不复用这里）
        if (!CoreConstants.POST_STATUS_PUBLISHED.equals(post.getStatus()) && !owner) {
            throw BizException.of(ResultCode.BIZ_POST_NOT_FOUND);
        }
        if (!owner && socialService.invisibleUserIds(userId).contains(post.getAuthorId())) {
            throw BizException.of(ResultCode.BIZ_POST_NOT_FOUND);
        }

        increaseViewCount(postId);
        if (userId != null) {
            viewHistoryService.recordAsync(userId, postId);
        }

        PostDetailVO vo = PostDetailVO.of(post);
        vo.setViewCount(post.getViewCount() == null ? 1 : post.getViewCount() + 1);
        vo.setOwner(owner);
        // 被打回/审核中的原因仅对作者本人可见（公开流已按 published 过滤，非作者看不到此帖）
        if (owner) {
            vo.setModerationReason(post.getModerationReason());
        }
        vo.setBoardTitle(boardService.titleOf(post.getBoardId()));
        vo.setAuthor(userService.briefMap(List.of(post.getAuthorId())).get(post.getAuthorId()));
        if (userId != null) {
            vo.setLiked(likeExists(postId, userId));
            vo.setFavorited(favoriteExists(postId, userId));
        }
        return vo;
    }

    @Override
    public PageResult<PostVO> myPosts(Long userId, PageQuery query) {
        Page<Post> page = postMapper.selectPage(Page.of(query.getPage(), query.getSize()),
                Wrappers.<Post>lambdaQuery()
                        .eq(Post::getAuthorId, userId)
                        .ne(Post::getStatus, CoreConstants.POST_STATUS_DELETED)
                        .orderByDesc(Post::getId));
        List<PostVO> list = toVoList(page.getRecords());
        fillUserFlags(userId, list);
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public PageResult<PostVO> myFavorites(Long userId, PageQuery query) {
        Page<PostFavorite> page = postFavoriteMapper.selectPage(Page.of(query.getPage(), query.getSize()),
                Wrappers.<PostFavorite>lambdaQuery()
                        .eq(PostFavorite::getUserId, userId)
                        .orderByDesc(PostFavorite::getId));
        List<Long> postIds = page.getRecords().stream().map(PostFavorite::getPostId).toList();
        if (postIds.isEmpty()) {
            return PageResult.empty();
        }
        List<Post> posts = postMapper.selectList(Wrappers.<Post>lambdaQuery()
                .in(Post::getId, postIds)
                .eq(Post::getStatus, CoreConstants.POST_STATUS_PUBLISHED));
        // 按收藏时间排序，而不是帖子 ID 顺序
        Map<Long, Post> postMap = new HashMap<>(posts.size());
        posts.forEach(p -> postMap.put(p.getId(), p));
        List<Post> ordered = new ArrayList<>(postIds.size());
        for (Long id : postIds) {
            Post p = postMap.get(id);
            if (p != null) {
                ordered.add(p);
            }
        }
        List<PostVO> list = toVoList(ordered);
        fillUserFlags(userId, list);
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public PageResult<PostVO> myLiked(Long userId, PageQuery query) {
        Page<PostLike> page = postLikeMapper.selectPage(Page.of(query.getPage(), query.getSize()),
                Wrappers.<PostLike>lambdaQuery()
                        .eq(PostLike::getUserId, userId)
                        .orderByDesc(PostLike::getId));
        List<Long> postIds = page.getRecords().stream().map(PostLike::getPostId).toList();
        if (postIds.isEmpty()) {
            return PageResult.empty();
        }
        List<Post> posts = postMapper.selectList(Wrappers.<Post>lambdaQuery()
                .in(Post::getId, postIds)
                .eq(Post::getStatus, CoreConstants.POST_STATUS_PUBLISHED));
        Map<Long, Post> postMap = new HashMap<>(posts.size());
        posts.forEach(p -> postMap.put(p.getId(), p));
        // 按点赞时间排序，而不是帖子 ID 顺序
        List<Post> ordered = new ArrayList<>(postIds.size());
        for (Long id : postIds) {
            Post p = postMap.get(id);
            if (p != null) {
                ordered.add(p);
            }
        }
        List<PostVO> list = toVoList(ordered);
        fillUserFlags(userId, list);
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public long myEarnedLikes(Long userId) {
        List<Long> postIds = postMapper.selectList(Wrappers.<Post>lambdaQuery()
                .select(Post::getId)
                .eq(Post::getAuthorId, userId)
                .eq(Post::getStatus, CoreConstants.POST_STATUS_PUBLISHED))
                .stream().map(Post::getId).toList();
        if (postIds.isEmpty()) {
            return 0L;
        }
        return postLikeMapper.selectCount(Wrappers.<PostLike>lambdaQuery()
                .in(PostLike::getPostId, postIds));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleLike(Long userId, Long postId, boolean like) {
        Post post = requireVisiblePost(postId);
        if (like) {
            if (likeExists(postId, userId)) {
                return true;
            }
            PostLike entity = new PostLike();
            entity.setPostId(postId);
            entity.setUserId(userId);
            try {
                postLikeMapper.insert(entity);
            } catch (DuplicateKeyException e) {
                // 并发重复点赞，唯一索引兜底：不再重复加计数
                log.debug("[POST] 重复点赞被唯一索引拦截 postId={} userId={}", postId, userId);
                return true;
            }
            increaseCounter(postId, "like_count", 1);
            // actorName 在这里查好带走：digital 库查不到 core 用户昵称，通知文案要点名只能由 core 提供
            eventPublisher.publish(CommonConstants.EVENT_POST_LIKED, DomainEventPublisher.payload(
                    "postId", postId,
                    "authorId", post.getAuthorId(),
                    "userId", userId,
                    "actorName", nicknameOf(userId)));
            return true;
        }

        int removed = postLikeMapper.delete(Wrappers.<PostLike>lambdaQuery()
                .eq(PostLike::getPostId, postId)
                .eq(PostLike::getUserId, userId));
        if (removed > 0) {
            increaseCounter(postId, "like_count", -1);
        }
        return false;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleFavorite(Long userId, Long postId, boolean favorite) {
        requireVisiblePost(postId);
        if (favorite) {
            if (favoriteExists(postId, userId)) {
                return true;
            }
            PostFavorite entity = new PostFavorite();
            entity.setPostId(postId);
            entity.setUserId(userId);
            try {
                postFavoriteMapper.insert(entity);
            } catch (DuplicateKeyException e) {
                log.debug("[POST] 重复收藏被唯一索引拦截 postId={} userId={}", postId, userId);
            }
            return true;
        }
        postFavoriteMapper.delete(Wrappers.<PostFavorite>lambdaQuery()
                .eq(PostFavorite::getPostId, postId)
                .eq(PostFavorite::getUserId, userId));
        return false;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByAuthor(Long userId, Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw BizException.of(ResultCode.BIZ_POST_NOT_FOUND);
        }
        if (!Objects.equals(post.getAuthorId(), userId)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN);
        }
        // 内容态删除只改 status，不写 deleted_at：deleted_at 留给数据清理。
        // 被举报的帖子如果物理/逻辑删掉，后台复核举报时就查无对证了。
        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .set(Post::getStatus, CoreConstants.POST_STATUS_DELETED)
                .set(Post::getUpdatedAt, System.currentTimeMillis())
                .eq(Post::getId, postId));
        bumpFeedVersion(post.getCampusId());
    }

    /* ================================================================ 供其他模块复用 */

    @Override
    public Post requireVisiblePost(Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null || !CoreConstants.POST_STATUS_PUBLISHED.equals(post.getStatus())) {
            throw BizException.of(ResultCode.BIZ_POST_NOT_FOUND);
        }
        return post;
    }

    @Override
    public void syncCommentCount(Long postId, int delta, Long lastCommentAt) {
        if (delta == 0 && lastCommentAt == null) {
            return;
        }
        String expression = delta >= 0
                ? "comment_count = comment_count + " + delta
                : "comment_count = GREATEST(comment_count - " + Math.abs(delta) + ", 0)";
        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .setSql(expression)
                .set(lastCommentAt != null, Post::getLastCommentAt, lastCommentAt)
                .set(Post::getUpdatedAt, System.currentTimeMillis())
                .eq(Post::getId, postId));
    }

    @Override
    public List<Post> listByIds(Collection<Long> postIds) {
        return postIds.isEmpty()
                ? List.of()
                : postMapper.selectList(Wrappers.<Post>lambdaQuery().in(Post::getId, postIds));
    }

    /* ================================================================ 管理后台 */

    @Override
    public PageResult<AdminPostVO> adminPage(AdminPostQuery query) {
        LambdaQueryWrapper<Post> wrapper = Wrappers.<Post>lambdaQuery()
                .eq(query.getId() != null, Post::getId, query.getId())
                .like(StringUtils.hasText(query.getKeyword()), Post::getTitle, query.getKeyword())
                .eq(StringUtils.hasText(query.getStatus()), Post::getStatus, query.getStatus())
                .eq(StringUtils.hasText(query.getAuditStatus()), Post::getAuditStatus, query.getAuditStatus())
                .eq(query.getBoardId() != null, Post::getBoardId, query.getBoardId())
                .eq(query.getSchoolId() != null, Post::getSchoolId, query.getSchoolId())
                .eq(query.getCampusId() != null, Post::getCampusId, query.getCampusId())
                .eq(query.getAuthorId() != null, Post::getAuthorId, query.getAuthorId())
                .orderByDesc(Post::getId);
        Page<Post> page = postMapper.selectPage(Page.of(query.getPage(), query.getSize()), wrapper);

        List<Post> records = page.getRecords();
        Map<Long, UserBriefVO> authors = userService.briefMap(records.stream().map(Post::getAuthorId).toList());
        List<AdminPostVO> list = records.stream().map(p -> {
            AdminPostVO vo = AdminPostVO.of(p);
            vo.setAuthor(authors.get(p.getAuthorId()));
            return vo;
        }).toList();
        return PageResult.of(list, page.getTotal(), query.getPage(), query.getSize());
    }

    @Override
    public AdminPostVO adminDetail(Long postId) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw BizException.of(ResultCode.BIZ_POST_NOT_FOUND);
        }
        AdminPostVO vo = AdminPostVO.of(post);
        vo.setAuthor(userService.briefMap(List.of(post.getAuthorId())).get(post.getAuthorId()));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminUpdateStatus(Long adminId, Long postId, String status, String reason) {
        if (!ADMIN_STATUS.contains(status)) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "不支持的帖子状态：" + status);
        }
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw BizException.of(ResultCode.BIZ_POST_NOT_FOUND);
        }

        Post patch = new Post();
        patch.setId(postId);
        patch.setStatus(status);
        patch.setModeratedBy(adminId);
        patch.setModerationReason(reason);
        patch.setModeratedAt(System.currentTimeMillis());
        // 人工判定优先于机器判定：审核通过即把 audit_status 收敛为 pass，避免前端再看到 review 态
        if (CoreConstants.POST_STATUS_PUBLISHED.equals(status)) {
            patch.setAuditStatus(CoreConstants.AUDIT_PASS);
        } else if (CoreConstants.POST_STATUS_BLOCKED.equals(status)) {
            patch.setAuditStatus(CoreConstants.AUDIT_BLOCKED);
        }
        postMapper.updateById(patch);
        bumpFeedVersion(post.getCampusId());
        log.info("[ADMIN] 帖子审核 postId={} {} -> {} adminId={} reason={}",
                postId, post.getStatus(), status, adminId, reason);

        // 只有「下架 / 删除」才通知作者；审核通过属于恢复正常，没必要打扰
        if (CoreConstants.POST_STATUS_BLOCKED.equals(status) || CoreConstants.POST_STATUS_DELETED.equals(status)) {
            // adminId 是 digital 库的后台账号，core 查不到昵称，由 digital 消费端回查 AdminUser 补名
            eventPublisher.publish(CommonConstants.EVENT_POST_MODERATED, DomainEventPublisher.payload(
                    "postId", postId,
                    "authorId", post.getAuthorId(),
                    "adminId", adminId,
                    "status", status,
                    "reason", reason));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminUpdateFlags(Long adminId, Long postId, AdminPostFlagRequest request) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw BizException.of(ResultCode.BIZ_POST_NOT_FOUND);
        }
        Post patch = new Post();
        patch.setId(postId);
        patch.setPinned(request.getPinned());
        patch.setFeatured(request.getFeatured());
        if (request.getTrending() != null) {
            patch.setTrending(request.getTrending());
            if (Integer.valueOf(FLAG_ON).equals(request.getTrending())) {
                // 兼容运营热门标记；自动热榜不再依赖该字段。
                patch.setTrendingAt(System.currentTimeMillis());
            } else {
                // updateById 会忽略 null 字段，清空 trending_at 必须显式走 lambdaUpdate
                postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                        .set(Post::getTrendingAt, null)
                        .eq(Post::getId, postId));
            }
            evictTrending(post.getCampusId());
        }
        postMapper.updateById(patch);
        bumpFeedVersion(post.getCampusId());
        log.info("[ADMIN] 帖子运营标记 postId={} pinned={} featured={} trending={} adminId={}",
                postId, request.getPinned(), request.getFeatured(), request.getTrending(), adminId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rejectPost(Long adminId, Long postId, String reason) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw BizException.of(ResultCode.BIZ_POST_NOT_FOUND);
        }
        Post patch = new Post();
        patch.setId(postId);
        patch.setStatus(CoreConstants.POST_STATUS_REJECTED);
        patch.setModeratedBy(adminId);
        patch.setModerationReason(reason);
        patch.setModeratedAt(System.currentTimeMillis());
        postMapper.updateById(patch);
        // 公开信息流只查 published，bump 版本即可让被打回帖从首页/列表消失
        bumpFeedVersion(post.getCampusId());
        log.info("[FORUM-ADMIN] 帖子打回 postId={} adminId={} reason={}", postId, adminId, reason);

        // 前台论坛管理员本身就是 core 用户，昵称在这里查得到，直接带走
        eventPublisher.publish(CommonConstants.EVENT_POST_REJECTED, DomainEventPublisher.payload(
                "postId", postId,
                "authorId", post.getAuthorId(),
                "adminId", adminId,
                "adminName", nicknameOf(adminId),
                "reason", reason));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recallByPlatform(Long postId, String reason) {
        Post post = postMapper.selectById(postId);
        if (post == null) {
            throw BizException.of(ResultCode.BIZ_POST_NOT_FOUND);
        }
        if (CoreConstants.POST_STATUS_BLOCKED.equals(post.getStatus())) {
            // 已经是下架态，重复调用直接返回，避免给作者刷第二条撤回通知
            return;
        }

        Post patch = new Post();
        patch.setId(postId);
        patch.setStatus(CoreConstants.POST_STATUS_BLOCKED);
        patch.setAuditStatus(CoreConstants.AUDIT_BLOCKED);
        patch.setModerationReason(reason);
        patch.setModeratedAt(System.currentTimeMillis());
        // moderated_by 刻意留空：这是平台/机审行为，没有具体责任人，通知文案也不署名
        postMapper.updateById(patch);
        bumpFeedVersion(post.getCampusId());
        log.info("[PLATFORM] 帖子平台撤回 postId={} reason={}", postId, reason);

        eventPublisher.publish(CommonConstants.EVENT_POST_RECALLED, DomainEventPublisher.payload(
                "postId", postId,
                "authorId", post.getAuthorId(),
                "reason", reason));
    }

    /* ================================================================ 内部方法 */

    /**
     * 取用户昵称，查不到返回 null（通知文案会自动退化成"有人…"，不影响主流程）。
     * <p>事件发布时就把昵称查好带走：digital 是独立库，拿到 userId 也查不出 core 的昵称。
     */
    private String nicknameOf(Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            UserBriefVO brief = userService.briefMap(List.of(userId)).get(userId);
            return brief == null ? null : brief.getNickname();
        } catch (Exception e) {
            log.debug("[POST] 查询昵称失败 userId={} cause={}", userId, e.getMessage());
            return null;
        }
    }

    /** 取两份判定中更严格的那个：blocked > review > pass。 */
    private AuditDecision worst(AuditDecision a, AuditDecision b) {
        if (a.blocked()) {
            return a;
        }
        if (b.blocked()) {
            return b;
        }
        if (a.needReview()) {
            return a;
        }
        return b.needReview() ? b : a;
    }

    private boolean likeExists(Long postId, Long userId) {
        return postLikeMapper.selectCount(Wrappers.<PostLike>lambdaQuery()
                .eq(PostLike::getPostId, postId)
                .eq(PostLike::getUserId, userId)) > 0;
    }

    private boolean favoriteExists(Long postId, Long userId) {
        return postFavoriteMapper.selectCount(Wrappers.<PostFavorite>lambdaQuery()
                .eq(PostFavorite::getPostId, postId)
                .eq(PostFavorite::getUserId, userId)) > 0;
    }

    /** 冗余计数原子增减，本项目唯一允许使用 setSql 的场景（计数器）。 */
    private void increaseCounter(Long postId, String column, int delta) {
        String expression = delta >= 0
                ? column + " = " + column + " + " + delta
                : column + " = GREATEST(" + column + " - " + Math.abs(delta) + ", 0)";
        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .setSql(expression)
                .set(Post::getUpdatedAt, System.currentTimeMillis())
                .eq(Post::getId, postId));
    }

    /** 浏览数自增，不动 updated_at（浏览不算内容变更，避免把帖子刷到「最近更新」上）。 */
    private void increaseViewCount(Long postId) {
        postMapper.update(null, Wrappers.<Post>lambdaUpdate()
                .setSql("view_count = view_count + 1")
                .eq(Post::getId, postId));
    }

    private PageResult<PostVO> queryFeed(Long schoolId, Long campusId, FeedQuery query) {
        Page<Post> page = postMapper.selectPage(Page.of(query.getPage(), query.getSize()),
                Wrappers.<Post>lambdaQuery()
                        .eq(Post::getStatus, CoreConstants.POST_STATUS_PUBLISHED)
                        .eq(schoolId != null, Post::getSchoolId, schoolId)
                        .eq(campusId != null, Post::getCampusId, campusId)
                        .eq(query.getBoardId() != null, Post::getBoardId, query.getBoardId())
                        .orderByDesc(Post::getPinned)
                        .orderByDesc(Post::getId));
        return PageResult.of(toVoList(page.getRecords()), page.getTotal(), query.getPage(), query.getSize());
    }

    /** 帖子 → VO 并批量回填作者摘要（防 N+1）。 */
    private List<PostVO> toVoList(List<Post> posts) {
        if (posts.isEmpty()) {
            return List.of();
        }
        Set<Long> authorIds = new LinkedHashSet<>();
        posts.forEach(p -> authorIds.add(p.getAuthorId()));
        Map<Long, UserBriefVO> authors = userService.briefMap(authorIds);
        List<PostVO> list = new ArrayList<>(posts.size());
        for (Post post : posts) {
            PostVO vo = PostVO.of(post);
            vo.setAuthor(authors.get(post.getAuthorId()));
            list.add(vo);
        }
        return list;
    }

    /**
     * 拉黑过滤：剔除「我拉黑的人 + 拉黑我的人」的帖子（设计文档 3.1）。
     * <p>在分页之后做，因此过滤后的条数可能少于 size——这是共享缓存换来的代价，前端按 hasMore 继续翻页即可。
     */
    private List<PostVO> filterInvisible(Long userId, List<PostVO> source) {
        if (userId == null || source.isEmpty()) {
            return new ArrayList<>(source);
        }
        Set<Long> invisible = socialService.invisibleUserIds(userId);
        if (invisible.isEmpty()) {
            return new ArrayList<>(source);
        }
        List<PostVO> list = new ArrayList<>(source.size());
        for (PostVO vo : source) {
            if (!invisible.contains(vo.getAuthorId())) {
                list.add(vo);
            }
        }
        return list;
    }

    /** 批量回填当前用户的点赞/收藏状态（两条 IN 查询，不逐条查）。 */
    private void fillUserFlags(Long userId, List<PostVO> list) {
        if (userId == null || list.isEmpty()) {
            return;
        }
        List<Long> postIds = list.stream().map(PostVO::getId).toList();
        Set<Long> liked = idSet(postLikeMapper.selectList(Wrappers.<PostLike>lambdaQuery()
                .select(PostLike::getPostId)
                .eq(PostLike::getUserId, userId)
                .in(PostLike::getPostId, postIds)).stream().map(PostLike::getPostId).toList());
        Set<Long> favorited = idSet(postFavoriteMapper.selectList(Wrappers.<PostFavorite>lambdaQuery()
                .select(PostFavorite::getPostId)
                .eq(PostFavorite::getUserId, userId)
                .in(PostFavorite::getPostId, postIds)).stream().map(PostFavorite::getPostId).toList());
        for (PostVO vo : list) {
            vo.setLiked(liked.contains(vo.getId()));
            vo.setFavorited(favorited.contains(vo.getId()));
        }
    }

    private Set<Long> idSet(Collection<Long> ids) {
        return ids.isEmpty() ? Collections.emptySet() : new HashSet<>(ids);
    }

    /* ---------- 缓存 ---------- */

    private PageResult<PostVO> loadFeedFromCache(Long campusId, FeedQuery query, Long schoolId) {
        if (!feedCacheable(query)) {
            return null;
        }
        return readJson(feedKey(campusId, query, schoolId), new TypeReference<PageResult<PostVO>>() {
        });
    }

    private void saveFeedToCache(Long campusId, FeedQuery query, Long schoolId, PageResult<PostVO> value) {
        if (!feedCacheable(query)) {
            return;
        }
        writeJson(feedKey(campusId, query, schoolId), value, CoreConstants.TTL_FEED_SECONDS);
    }

    /** 只缓存前几页；深翻页命中率极低，缓存只会白占内存。 */
    private boolean feedCacheable(FeedQuery query) {
        return query.getPage() <= CoreConstants.FEED_CACHE_MAX_PAGE;
    }

    private String feedKey(Long campusId, FeedQuery query, Long schoolId) {
        return RedisKeys.feed(campusId, query.getPage())
                + ":v" + feedVersion(campusId)
                + ":" + schoolId + ":" + query.getBoardId() + ":" + query.getSize();
    }

    private long feedVersion(Long campusId) {
        try {
            String value = stringRedisTemplate.opsForValue().get(RedisKeys.feedVersion(campusId));
            return value == null ? 0L : Long.parseLong(value);
        } catch (Exception e) {
            log.warn("[POST] 读取信息流缓存版本失败，按未缓存处理 cause={}", e.getMessage());
            return -1L;
        }
    }

    private void bumpFeedVersion(Long campusId) {
        try {
            stringRedisTemplate.opsForValue().increment(RedisKeys.feedVersion(campusId));
        } catch (Exception e) {
            log.warn("[POST] 信息流缓存版本自增失败（缓存最长 {}s 后自然过期）cause={}",
                    CoreConstants.TTL_FEED_SECONDS, e.getMessage());
        }
    }

    private void evictTrending(Long campusId) {
        try {
            for (int limit = 1; limit <= CoreConstants.TRENDING_MAX_LIMIT; limit++) {
                stringRedisTemplate.delete(RedisKeys.trending(campusId, limit));
            }
        } catch (Exception e) {
            log.warn("[POST] 热榜缓存清理失败（最长 {}s 后自然过期）cause={}",
                    CoreConstants.TTL_TRENDING_SECONDS, e.getMessage());
        }
    }

    private <T> T readJson(String key, TypeReference<T> type) {
        try {
            String json = stringRedisTemplate.opsForValue().get(key);
            return json == null ? null : objectMapper.readValue(json, type);
        } catch (Exception e) {
            // 缓存读失败一律回落查库，不能让 Redis 抖动打穿业务
            log.warn("[POST] 读缓存失败 key={} cause={}", key, e.getMessage());
            return null;
        }
    }

    private void writeJson(String key, Object value, long ttlSeconds) {
        try {
            stringRedisTemplate.opsForValue()
                    .set(key, objectMapper.writeValueAsString(value), Duration.ofSeconds(ttlSeconds));
        } catch (Exception e) {
            log.warn("[POST] 写缓存失败 key={} cause={}", key, e.getMessage());
        }
    }
}
