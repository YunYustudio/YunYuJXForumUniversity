package yunyu.jxforum.core.post.service.impl;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.util.RedisKeys;
import yunyu.jxforum.core.post.entity.Post;
import yunyu.jxforum.core.post.mapper.PostMapper;
import yunyu.jxforum.core.post.service.ViewHistoryService;
import yunyu.jxforum.core.post.vo.ViewHistoryVO;
import yunyu.jxforum.core.social.service.SocialService;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.UserBriefVO;

@Slf4j
@Service
public class ViewHistoryServiceImpl implements ViewHistoryService {
    static final int MAX_LIMIT = 50;
    static final Duration TTL = Duration.ofHours(24);
    private static final DefaultRedisScript<Long> RECORD_SCRIPT = new DefaultRedisScript<>(
            "redis.call('ZADD', KEYS[1], ARGV[1], ARGV[2]); "
                    + "redis.call('EXPIRE', KEYS[1], ARGV[3]); return 1", Long.class);

    private final StringRedisTemplate redis;
    private final PostMapper postMapper;
    private final UserService userService;
    private final SocialService socialService;
    private final Executor executor;

    public ViewHistoryServiceImpl(StringRedisTemplate redis, PostMapper postMapper,
            UserService userService, SocialService socialService,
            @Qualifier("viewHistoryExecutor") Executor executor) {
        this.redis = redis;
        this.postMapper = postMapper;
        this.userService = userService;
        this.socialService = socialService;
        this.executor = executor;
    }

    @Override
    public void recordAsync(long userId, long postId) {
        executor.execute(() -> record(userId, postId));
    }

    private void record(long userId, long postId) {
        try {
            String key = RedisKeys.userViewHistory(userId);
            redis.execute(RECORD_SCRIPT, List.of(key), String.valueOf(System.currentTimeMillis()),
                    String.valueOf(postId), String.valueOf(TTL.toSeconds()));
        } catch (Exception e) {
            log.warn("[VIEW] 浏览足迹写入失败: user={}, post={}, msg={}", userId, postId, e.getMessage());
        }
    }

    @Override
    public List<ViewHistoryVO> recentByUser(long userId, int limit) {
        int size = Math.min(Math.max(limit, 1), MAX_LIMIT);
        try {
            Set<TypedTuple<String>> tuples = redis.opsForZSet()
                    .reverseRangeWithScores(RedisKeys.userViewHistory(userId), 0, size - 1L);
            if (tuples == null || tuples.isEmpty()) return List.of();

            List<Long> ids = new ArrayList<>(tuples.size());
            Map<Long, Long> viewedAt = new HashMap<>();
            for (TypedTuple<String> tuple : tuples) {
                try {
                    Long id = Long.valueOf(tuple.getValue());
                    ids.add(id);
                    viewedAt.put(id, tuple.getScore() == null ? null : tuple.getScore().longValue());
                } catch (NumberFormatException ignored) {
                    log.debug("[VIEW] 忽略非法帖子 ID: {}", tuple.getValue());
                }
            }
            if (ids.isEmpty()) return List.of();

            Collection<Post> found = postMapper.selectList(Wrappers.<Post>lambdaQuery()
                    .in(Post::getId, ids)
                    .eq(Post::getStatus, CoreConstants.POST_STATUS_PUBLISHED));
            Map<Long, Post> posts = new HashMap<>();
            found.forEach(post -> posts.put(post.getId(), post));
            Set<Long> invisible = socialService.invisibleUserIds(userId);
            Set<Long> authorIds = new LinkedHashSet<>();
            posts.values().stream().filter(p -> !invisible.contains(p.getAuthorId()))
                    .forEach(p -> authorIds.add(p.getAuthorId()));
            Map<Long, UserBriefVO> authors = userService.briefMap(authorIds);

            List<ViewHistoryVO> result = new ArrayList<>(ids.size());
            for (Long id : ids) {
                Post post = posts.get(id);
                if (post == null || invisible.contains(post.getAuthorId())) continue;
                result.add(toVo(post, authors.get(post.getAuthorId()), viewedAt.get(id)));
            }
            return result;
        } catch (Exception e) {
            log.warn("[VIEW] 浏览足迹查询失败: user={}, msg={}", userId, e.getMessage());
            return List.of();
        }
    }

    private ViewHistoryVO toVo(Post post, UserBriefVO author, Long viewedAt) {
        ViewHistoryVO vo = new ViewHistoryVO();
        vo.setPostId(post.getId());
        vo.setBoardId(post.getBoardId());
        vo.setAuthorId(post.getAuthorId());
        vo.setAuthor(author);
        vo.setTitle(post.getTitle());
        vo.setContent(summarize(post.getContent()));
        vo.setCover(post.getImages() == null || post.getImages().isEmpty() ? null : post.getImages().get(0));
        vo.setLikeCount(post.getLikeCount());
        vo.setCommentCount(post.getCommentCount());
        vo.setViewedAt(viewedAt);
        return vo;
    }

    private String summarize(String content) {
        if (content == null) return null;
        String plain = content.replaceAll("\\s+", " ").trim();
        return plain.length() <= 120 ? plain : plain.substring(0, 120) + "…";
    }
}
