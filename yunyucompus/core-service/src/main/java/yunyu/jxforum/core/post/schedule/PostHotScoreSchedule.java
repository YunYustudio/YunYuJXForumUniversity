package yunyu.jxforum.core.post.schedule;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.core.post.entity.Post;
import yunyu.jxforum.core.post.mapper.PostMapper;
import yunyu.jxforum.core.support.constant.CoreConstants;

/** 每 5 分钟重算最近 48 小时已发布帖子的自动热榜分数。 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PostHotScoreSchedule {

    private static final long CANDIDATE_WINDOW_MILLIS = 48L * 60 * 60 * 1000;
    private static final double GRAVITY = 2.0D;
    private static final double DECAY_POWER = 1.5D;

    private final PostMapper postMapper;

    @Scheduled(cron = "0 */5 * * * *")
    public void refreshHotScores() {
        long now = System.currentTimeMillis();
        long since = now - CANDIDATE_WINDOW_MILLIS;
        List<Post> posts = postMapper.selectList(Wrappers.<Post>lambdaQuery()
                .eq(Post::getStatus, CoreConstants.POST_STATUS_PUBLISHED)
                .ge(Post::getCreatedAt, since));
        for (Post post : posts) {
            Post patch = new Post();
            patch.setId(post.getId());
            patch.setHotScore(calculate(post, now));
            patch.setHotScoreAt(now);
            postMapper.updateById(patch);
        }
        if (!posts.isEmpty()) {
            log.debug("[HOT] refreshed {} post scores", posts.size());
        }
    }

    static double calculate(Post post, long now) {
        long createdAt = post.getCreatedAt() == null ? now : post.getCreatedAt();
        double ageHours = Math.max(0D, (now - createdAt) / 3_600_000D);
        double interactions = 5D * safe(post.getLikeCount())
                + 8D * safe(post.getCommentCount())
                + safe(post.getViewCount());
        return interactions / Math.pow(ageHours + GRAVITY, DECAY_POWER);
    }

    private static int safe(Integer value) {
        return value == null ? 0 : Math.max(0, value);
    }
}
