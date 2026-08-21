package yunyu.jxforum.core.post.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.concurrent.Executor;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.RedisScript;

import yunyu.jxforum.common.util.RedisKeys;
import yunyu.jxforum.core.post.mapper.PostMapper;
import yunyu.jxforum.core.social.service.SocialService;
import yunyu.jxforum.core.user.service.UserService;

class ViewHistoryServiceImplTest {
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    private final PostMapper postMapper = mock(PostMapper.class);
    private final UserService userService = mock(UserService.class);
    private final SocialService socialService = mock(SocialService.class);
    private final Executor directExecutor = Runnable::run;

    @Test
    void recordUsesAtomicScriptAndExpectedKey() {
        ViewHistoryServiceImpl service = service();

        service.recordAsync(12L, 34L);

        verify(redis).execute(any(RedisScript.class), anyList(), any(), any(), any());
        assertThat(RedisKeys.userViewHistory(12L)).isEqualTo("view:h:12");
    }

    @Test
    void recentDegradesToEmptyWhenRedisIsUnavailable() {
        @SuppressWarnings("unchecked")
        ZSetOperations<String, String> zset = mock(ZSetOperations.class);
        when(redis.opsForZSet()).thenReturn(zset);
        when(zset.reverseRangeWithScores(any(), any(Long.class), any(Long.class)))
                .thenThrow(new RedisConnectionFailureException("offline"));

        assertThat(service().recentByUser(12L, 50)).isEqualTo(List.of());
    }

    @Test
    void recentReturnsEmptyForMissingKey() {
        @SuppressWarnings("unchecked")
        ZSetOperations<String, String> zset = mock(ZSetOperations.class);
        when(redis.opsForZSet()).thenReturn(zset);
        when(zset.reverseRangeWithScores(any(), any(Long.class), any(Long.class))).thenReturn(Set.of());

        assertThat(service().recentByUser(12L, 0)).isEmpty();
    }

    private ViewHistoryServiceImpl service() {
        return new ViewHistoryServiceImpl(redis, postMapper, userService, socialService, directExecutor);
    }
}
