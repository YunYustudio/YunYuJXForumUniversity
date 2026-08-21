package yunyu.jxforum.common.storage;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 文件存储配置。
 */
@Component
@ConfigurationProperties(prefix = "yunyu.file-storage")
public class FileStorageProperties {

    /** 存储类型：local（本地文件系统）/ cos（腾讯云对象存储，后续接入）。 */
    private String type = "local";

    /** 本地存储根目录。 */
    private String localBasePath = "./uploads";

    /** 本地存储访问 URL 前缀。 */
    private String localBaseUrl = "/uploads";

    /** 最大文件大小（字节），默认 5MB。 */
    private long maxFileSize = 5L * 1024 * 1024;

    /** 允许的 MIME 类型（逗号分隔）。 */
    private String allowedTypes = "image/jpeg,image/png,image/gif";

    /** 允许的扩展名白名单（逗号分隔，小写，无点）。 */
    private String allowedExtensions = "jpg,jpeg,png,gif";

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getLocalBasePath() {
        return localBasePath;
    }

    public void setLocalBasePath(String localBasePath) {
        this.localBasePath = localBasePath;
    }

    public String getLocalBaseUrl() {
        return localBaseUrl;
    }

    public void setLocalBaseUrl(String localBaseUrl) {
        this.localBaseUrl = localBaseUrl;
    }

    public long getMaxFileSize() {
        return maxFileSize;
    }

    public void setMaxFileSize(long maxFileSize) {
        this.maxFileSize = maxFileSize;
    }

    public String getAllowedTypes() {
        return allowedTypes;
    }

    public void setAllowedTypes(String allowedTypes) {
        this.allowedTypes = allowedTypes;
    }

    public String getAllowedExtensions() {
        return allowedExtensions;
    }

    public void setAllowedExtensions(String allowedExtensions) {
        this.allowedExtensions = allowedExtensions;
    }

    /** 解析允许的 MIME 类型集合。 */
    public Set<String> allowedTypeSet() {
        return new HashSet<>(Arrays.asList(allowedTypes.split(",")));
    }

    /** 解析允许的扩展名集合（小写）。 */
    public Set<String> allowedExtensionSet() {
        Set<String> set = new HashSet<>();
        for (String ext : allowedExtensions.split(",")) {
            String trimmed = ext.trim().toLowerCase();
            if (!trimmed.isEmpty()) {
                set.add(trimmed);
            }
        }
        return set;
    }
}
