package yunyu.jxforum.digital.admin.support;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import org.springframework.util.StringUtils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 角色 {@code permissions} 字段的 JSON 数组 ⇄ List&lt;String&gt; 编解码。
 * <p>DB 列为 json，MyBatis 以字符串读写；解析失败一律降级为空集合，避免脏数据导致整个后台不可用。
 */
public final class PermissionCodec {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final TypeReference<List<String>> LIST_TYPE = new TypeReference<>() {
    };

    private PermissionCodec() {
    }

    public static List<String> decode(String json) {
        if (!StringUtils.hasText(json)) {
            return List.of();
        }
        try {
            List<String> parsed = MAPPER.readValue(json, LIST_TYPE);
            return parsed == null ? List.of() : parsed;
        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * 序列化为 JSON 数组文本；null / 空一律写 {@code []}，保证 json 列非法值不会落库。
     */
    public static String encode(List<String> permissions) {
        List<String> cleaned = new ArrayList<>(new LinkedHashSet<>(
                permissions == null ? List.<String>of() : permissions.stream()
                        .filter(StringUtils::hasText)
                        .map(String::trim)
                        .toList()));
        try {
            return MAPPER.writeValueAsString(cleaned);
        } catch (Exception e) {
            return "[]";
        }
    }
}
