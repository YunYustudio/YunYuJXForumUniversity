package yunyu.jxforum.core.post.schedule;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import yunyu.jxforum.core.post.entity.Post;

class PostHotScoreScheduleTest {

    private static final long NOW = 1_700_000_000_000L;

    @Test
    void moreInteractionsProduceHigherScoreAtSameAge() {
        Post quiet = post(1, 1, 10, 2);
        Post active = post(10, 5, 100, 2);

        assertThat(PostHotScoreSchedule.calculate(active, NOW))
                .isGreaterThan(PostHotScoreSchedule.calculate(quiet, NOW));
    }

    @Test
    void olderPostDecaysWithSameInteractions() {
        Post recent = post(10, 5, 100, 2);
        Post old = post(10, 5, 100, 24);

        assertThat(PostHotScoreSchedule.calculate(recent, NOW))
                .isGreaterThan(PostHotScoreSchedule.calculate(old, NOW));
    }

    @Test
    void nullCountersAreTreatedAsZero() {
        Post post = new Post();
        post.setCreatedAt(NOW);

        assertThat(PostHotScoreSchedule.calculate(post, NOW)).isZero();
    }

    private static Post post(int likes, int comments, int views, int ageHours) {
        Post post = new Post();
        post.setLikeCount(likes);
        post.setCommentCount(comments);
        post.setViewCount(views);
        post.setCreatedAt(NOW - ageHours * 3_600_000L);
        return post;
    }
}
