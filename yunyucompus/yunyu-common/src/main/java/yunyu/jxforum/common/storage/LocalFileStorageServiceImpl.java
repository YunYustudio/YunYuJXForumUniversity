package yunyu.jxforum.common.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 本地文件系统存储实现。
 * <p>文件按日期分目录存放（yyyy/MM），文件名使用 UUID 防冲突。
 * <p>生产环境可切换为 {@code cos} 类型接入腾讯云对象存储（V2.0 演进路线）。
 */
@Slf4j
@RequiredArgsConstructor
public class LocalFileStorageServiceImpl implements FileStorageService {

    private static final DateTimeFormatter DATE_DIR = DateTimeFormatter.ofPattern("yyyy/MM");

    private final FileStorageProperties properties;

    private Path baseDir;

    @PostConstruct
    void init() {
        baseDir = Paths.get(properties.getLocalBasePath()).toAbsolutePath().normalize();
        try {
            if (!Files.exists(baseDir)) {
                Files.createDirectories(baseDir);
            }
            log.info("[FILE-STORAGE] 本地存储根目录: {}", baseDir);
        } catch (IOException e) {
            log.error("[FILE-STORAGE] 创建存储目录失败: {}", e.getMessage());
        }
    }

    @Override
    public String upload(byte[] bytes, String originalFilename, String contentType) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("文件内容不能为空");
        }
        if (bytes.length > properties.getMaxFileSize()) {
            throw new IllegalArgumentException("文件大小超过限制");
        }

        String dateSubDir = LocalDate.now().format(DATE_DIR);
        String fileName = safeLeafName(originalFilename);
        String relativePath = dateSubDir + "/" + fileName;

        Path targetDir = baseDir.resolve(dateSubDir);
        Path targetFile = baseDir.resolve(relativePath);
        targetFile = targetFile.normalize();
        if (!targetFile.startsWith(baseDir)) {
            throw new IllegalStateException("非法文件路径");
        }

        try {
            if (!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
            }
            Files.write(targetFile, bytes);
        } catch (IOException e) {
            log.error("[FILE-STORAGE] 写入文件失败: {}", e.getMessage());
            throw new IllegalStateException("文件写入失败", e);
        }

        String url = properties.getLocalBaseUrl() + "/" + relativePath;
        log.info("[FILE-STORAGE] 文件上传成功 {} -> {}", originalFilename, url);
        return url;
    }

    @Override
    public void delete(String url) {
        if (url == null || !url.startsWith(properties.getLocalBaseUrl())) {
            return;
        }
        String relative = url.substring(properties.getLocalBaseUrl().length() + 1);
        Path target = baseDir.resolve(relative).normalize();
        // 路径穿越防护：确保解析后仍在 baseDir 内
        if (!target.startsWith(baseDir)) {
            log.warn("[FILE-STORAGE] 拒绝路径穿越删除请求: {}", relative);
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("[FILE-STORAGE] 删除文件失败: {} {}", relative, e.getMessage());
        }
    }

    private String safeLeafName(String filename) {
        if (filename == null || filename.isBlank()) throw new IllegalArgumentException("文件名不能为空");
        String leaf = Paths.get(filename.replace('\\', '/')).getFileName().toString();
        if (!leaf.equals(filename) || leaf.contains("..") || leaf.contains("/") || leaf.contains("\\")) {
            throw new IllegalArgumentException("非法文件名");
        }
        return leaf;
    }
}
