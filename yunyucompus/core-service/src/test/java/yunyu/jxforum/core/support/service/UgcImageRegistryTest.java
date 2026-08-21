package yunyu.jxforum.core.support.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import yunyu.jxforum.core.support.config.SysConfigReader;

class UgcImageRegistryTest {

    @Test
    void disabledImageCheckSkipsApprovalCredential() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        SysConfigReader config = mock(SysConfigReader.class);
        when(config.getBoolean("ugcImageCheckEnabled", true)).thenReturn(false);

        UgcImageRegistry registry = new UgcImageRegistry(redis, config);

        assertThatCode(() -> registry.requireApproved(1L, List.of("/uploads/old-image.jpg")))
                .doesNotThrowAnyException();
    }

    @Test
    void enabledImageCheckStillRequiresApprovalCredential() {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        SysConfigReader config = mock(SysConfigReader.class);
        when(config.getBoolean("ugcImageCheckEnabled", true)).thenReturn(true);
        @SuppressWarnings("unchecked")
        SetOperations<String, String> sets = mock(SetOperations.class);
        when(redis.opsForSet()).thenReturn(sets);
        when(sets.isMember("ugc:image:approved:1", "/uploads/image.jpg")).thenReturn(false);

        UgcImageRegistry registry = new UgcImageRegistry(redis, config);

        assertThatCode(() -> registry.requireApproved(1L, List.of("/uploads/image.jpg")))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("图片未通过安全检测");
    }
}
