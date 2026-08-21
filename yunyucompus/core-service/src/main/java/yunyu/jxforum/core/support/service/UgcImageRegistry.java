package yunyu.jxforum.core.support.service;

import java.time.Duration;
import java.util.Collection;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.support.config.SysConfigReader;

/** Records moderated image URLs and binds them to the uploading user. */
@Service
@RequiredArgsConstructor
public class UgcImageRegistry {

    private static final String KEY_PREFIX = "ugc:image:approved:";
    private static final Duration TTL = Duration.ofDays(7);

    private final StringRedisTemplate stringRedisTemplate;
    private final SysConfigReader sysConfigReader;

    public void register(Long userId, String url) {
        String key = key(userId);
        stringRedisTemplate.opsForSet().add(key, url);
        stringRedisTemplate.expire(key, TTL);
    }

    public void requireApproved(Long userId, Collection<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return;
        }
        // 后台关闭图片检测时，测试/本地环境允许直接使用已上传图片，不再要求微信检测凭证。
        if (!sysConfigReader.getBoolean("ugcImageCheckEnabled", true)) {
            return;
        }
        String key = key(userId);
        for (String url : urls) {
            if (!StringUtils.hasText(url)
                    || !Boolean.TRUE.equals(stringRedisTemplate.opsForSet().isMember(key, url))) {
                throw new BizException(ResultCode.COMMON_PARAM_INVALID, "图片未通过安全检测，请重新上传");
            }
        }
    }

    private String key(Long userId) {
        return KEY_PREFIX + userId;
    }
}
