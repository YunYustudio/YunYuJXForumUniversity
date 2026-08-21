package yunyu.jxforum.core.support.config;

import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;

/**
 * 系统配置读取器。
 * <p>配置源 {@code sysAll_config} 在 digital 库，core <b>不跨库查</b>，只读 Redis 缓存 {@code config:sysAll}
 * （digital 写后失效并广播 {@code config.changed}）。
 * <p>兼容两种缓存结构：Hash（field→value）与 String（JSON 对象）。读不到一律回退默认值，绝不因配置缺失中断主链路。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SysConfigReader {

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public String getString(String key, String defaultValue) {
        try {
            Object hashValue = stringRedisTemplate.opsForHash().get(CommonConstants.CACHE_SYS_CONFIG, key);
            if (hashValue != null) {
                return String.valueOf(hashValue);
            }
            String raw = stringRedisTemplate.opsForValue().get(CommonConstants.CACHE_SYS_CONFIG);
            if (StringUtils.hasText(raw)) {
                Map<?, ?> map = objectMapper.readValue(raw, Map.class);
                Object value = map.get(key);
                if (value != null) {
                    return String.valueOf(value);
                }
            }
        } catch (Exception e) {
            log.warn("[SYS-CONFIG] 读取失败，回退默认值 key={} default={} cause={}", key, defaultValue, e.getMessage());
        }
        return defaultValue;
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        String value = getString(key, null);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        return "1".equals(value) || "true".equalsIgnoreCase(value) || "on".equalsIgnoreCase(value);
    }

    public int getInt(String key, int defaultValue) {
        String value = getString(key, null);
        if (!StringUtils.hasText(value)) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
