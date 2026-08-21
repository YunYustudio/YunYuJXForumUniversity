package yunyu.jxforum.core.support.storage;

import org.springframework.util.StringUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.storage.FileStorageService;
import yunyu.jxforum.common.storage.LocalFileStorageServiceImpl;
import yunyu.jxforum.core.support.config.SysConfigReader;

/**
 * 文件存储路由：按后台「系统配置」动态选择本地 / COS。
 * <ul>
 *   <li>存储类型 = {@code cos} 且 COS 凭据完整（secretId/secretKey/bucket/region/domain 全配）→ 走 COS；</li>
 *   <li>其余情况一律回退本地存储（默认安全，绝不放空/报错）。</li>
 * </ul>
 * 配置来源为 Redis {@code config:sysAll} 的 {@code storageType} 字段（由后台写 digital 库同步）。
 * 运行时改配置即时切换，无需重启。
 */
@Slf4j
@RequiredArgsConstructor
public class RoutingFileStorageService implements FileStorageService {

    private final SysConfigReader sysConfigReader;
    private final LocalFileStorageServiceImpl localStorage;
    private final CosFileStorageServiceImpl cosStorage;

    /** 实际生效的存储类型快照，避免每次重复解析（仍按配置实时判断）。 */
    private String detectType() {
        String type = sysConfigReader.getString("storageType", "local");
        if (StringUtils.hasText(type) && "cos".equalsIgnoreCase(type.trim())) {
            if (!cosStorage.isConfigured()) {
                log.warn("[FILE-STORAGE] 配置为 COS 但凭据不完整，回退本地存储");
                return "local";
            }
            return "cos";
        }
        return "local";
    }

    @Override
    public String upload(byte[] bytes, String originalFilename, String contentType) {
        if ("cos".equals(detectType())) {
            return cosStorage.upload(bytes, originalFilename, contentType);
        }
        return localStorage.upload(bytes, originalFilename, contentType);
    }

    @Override
    public void delete(String url) {
        // 两种存储的 URL 前缀不同，delete 只对匹配前缀的生效（其余自动忽略），安全无冲突。
        cosStorage.delete(url);
        localStorage.delete(url);
    }
}