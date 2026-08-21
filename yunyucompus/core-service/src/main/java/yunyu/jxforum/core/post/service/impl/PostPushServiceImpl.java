package yunyu.jxforum.core.post.service.impl;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.core.board.entity.Board;
import yunyu.jxforum.core.board.mapper.BoardMapper;
import yunyu.jxforum.core.post.entity.Post;
import yunyu.jxforum.core.post.mapper.PostMapper;
import yunyu.jxforum.core.post.service.PostPushService;
import yunyu.jxforum.core.post.service.PostService;
import yunyu.jxforum.core.post.vo.PostDetailVO;
import yunyu.jxforum.core.post.vo.PostPushVO;
import yunyu.jxforum.core.support.constant.CoreConstants;
import yunyu.jxforum.core.user.service.UserService;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * {@link PostPushService} 实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PostPushServiceImpl implements PostPushService {

    /** 单次最多返回条数，防止 digital 一次拉太多把群刷屏。 */
    private static final int MAX_LIMIT = 100;
    private static final int DEFAULT_LIMIT = 20;
    /** 摘要截断长度。 */
    private static final int SUMMARY_LENGTH = 80;

    private final PostMapper postMapper;
    private final UserService userService;
    private final BoardMapper boardMapper;
    private final PostService postService;

    @Override
    public List<PostPushVO> pendingPush(Integer limit, Long sinceAt) {
        int size = limit == null || limit <= 0 ? DEFAULT_LIMIT : Math.min(limit, MAX_LIMIT);
        LambdaQueryWrapper<Post> wrapper = Wrappers.<Post>lambdaQuery()
                .eq(Post::getStatus, CoreConstants.POST_STATUS_PUBLISHED)
                .eq(Post::getAuditStatus, CoreConstants.AUDIT_PASS)
                .isNull(Post::getDeletedAt)
                .and(w -> w.eq(Post::getWecomPushed, 0).or().isNull(Post::getWecomPushed))
                .ge(sinceAt != null, Post::getCreatedAt, sinceAt)
                .orderByAsc(Post::getCreatedAt)
                .last("LIMIT " + size);
        List<Post> posts = postMapper.selectList(wrapper);
        if (posts.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, UserBriefVO> authors = briefMapQuietly(posts.stream()
                .map(Post::getAuthorId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet()));
        return posts.stream().map(p -> toVO(p, authors)).toList();
    }

    @Override
    public PostPushVO pushDetail(Long postId) {
        if (postId == null) {
            return null;
        }
        Post post = postMapper.selectById(postId);
        if (post == null || post.getDeletedAt() != null) {
            return null;
        }
        Map<Long, UserBriefVO> authors = post.getAuthorId() == null
                ? Collections.emptyMap()
                : briefMapQuietly(Set.of(post.getAuthorId()));
        return toVO(post, authors);
    }

    @Override
    public PostDetailVO detail(Long postId) {
        // 桌面推送助手以游客视角读取详情，不回填点赞/收藏等登录态
        return postService.detail(null, postId);
    }

    @Override
    public int markPushed(Collection<Long> postIds) {
        if (postIds == null || postIds.isEmpty()) {
            return 0;
        }
        Set<Long> ids = postIds.stream().filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return 0;
        }
        long now = System.currentTimeMillis();
        LambdaUpdateWrapper<Post> update = Wrappers.<Post>lambdaUpdate()
                .in(Post::getId, ids)
                .set(Post::getWecomPushed, 1)
                .set(Post::getWecomPushedAt, now);
        return postMapper.update(null, update);
    }

    private PostPushVO toVO(Post post, Map<Long, UserBriefVO> authors) {
        PostPushVO vo = new PostPushVO();
        vo.setId(post.getId());
        vo.setBoardId(post.getBoardId());
        vo.setAuthorId(post.getAuthorId());
        UserBriefVO author = post.getAuthorId() == null ? null : authors.get(post.getAuthorId());
        String nickname = author == null ? null : author.getNickname();
        vo.setAuthorNickname(nickname);
        vo.setAuthorName(nickname);
        vo.setSchoolId(post.getSchoolId());
        vo.setCampusId(post.getCampusId());
        vo.setTitle(post.getTitle());
        vo.setSummary(summarize(post.getContent()));
        vo.setBoardName(boardNameQuietly(post.getBoardId()));
        vo.setLikeCount(post.getLikeCount());
        vo.setCommentCount(post.getCommentCount());
        vo.setViewCount(post.getViewCount());
        vo.setCreatedAt(post.getCreatedAt());
        return vo;
    }

    /** 作者昵称只是锦上添花，查不到不影响推送。 */
    private Map<Long, UserBriefVO> briefMapQuietly(Set<Long> userIds) {
        if (userIds.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            return userService.briefMap(userIds);
        } catch (Exception e) {
            log.warn("[PUSH] 回填作者昵称失败（已忽略）cause={}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    /** 板块名称只是锦上添花，查不到不影响推送。 */
    private String boardNameQuietly(Long boardId) {
        if (boardId == null) {
            return null;
        }
        try {
            Board board = boardMapper.selectById(boardId);
            return board == null ? null : board.getTitle();
        } catch (Exception e) {
            log.warn("[PUSH] 回填板块名称失败（已忽略）boardId={} cause={}", boardId, e.getMessage());
            return null;
        }
    }

    private String summarize(String content) {
        if (content == null || content.isBlank()) {
            return "";
        }
        String plain = content.replaceAll("\\s+", " ").trim();
        return plain.length() <= SUMMARY_LENGTH ? plain : plain.substring(0, SUMMARY_LENGTH) + "…";
    }
}
