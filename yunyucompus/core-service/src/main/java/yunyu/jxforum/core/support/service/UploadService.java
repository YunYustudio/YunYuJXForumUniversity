package yunyu.jxforum.core.support.service;

import java.io.IOException;
import java.net.URI;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.common.storage.FileMagicBytesValidator;
import yunyu.jxforum.common.storage.FileStorageProperties;
import yunyu.jxforum.common.storage.FileStorageService;
import yunyu.jxforum.core.support.client.WxContentSecurityClient;
import yunyu.jxforum.core.user.service.UserService;

/** Unified upload pipeline: validate, security-check, then route to storage. */
@Slf4j
@Service
public class UploadService {

    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final FileStorageService storage;
    private final FileStorageProperties properties;
    private final ImageSecurityPayloadService imageSecurity;
    private final WxContentSecurityClient wxContentSecurity;
    private final UserService userService;
    private final UgcImageRegistry ugcImageRegistry;

    public UploadService(@Qualifier("fileStorageService") FileStorageService storage,
                         FileStorageProperties properties,
                         ImageSecurityPayloadService imageSecurity,
                         WxContentSecurityClient wxContentSecurity,
                         UserService userService,
                         UgcImageRegistry ugcImageRegistry) {
        this.storage = storage;
        this.properties = properties;
        this.imageSecurity = imageSecurity;
        this.wxContentSecurity = wxContentSecurity;
        this.userService = userService;
        this.ugcImageRegistry = ugcImageRegistry;
    }

    public UploadResult uploadImage(Long userId, MultipartFile file) {
        return uploadImage(file, userId);
    }

    /** Admin-managed assets use the same pipeline without the UGC WeChat moderation step. */
    public UploadResult uploadAdminImage(MultipartFile file) {
        return uploadImage(file, null);
    }

    private UploadResult uploadImage(MultipartFile file, Long ugcUserId) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "文件不能为空");
        }
        if (file.getSize() > properties.getMaxFileSize()) {
            throw BizException.of(ResultCode.BIZ_FILE_TOO_LARGE);
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            log.error("[FILE-UPLOAD] 读取文件内容失败 userId={}", ugcUserId, e);
            throw BizException.of(ResultCode.BIZ_FILE_UPLOAD_FAILED);
        }
        String extension = FileMagicBytesValidator.detectExtension(bytes);
        if (extension == null || !properties.allowedExtensionSet().contains(extension)) {
            throw BizException.of(ResultCode.BIZ_FILE_TYPE_NOT_ALLOWED);
        }

        // Preserve the existing UGC security contract: inspect a bounded detection copy,
        // while storing the original image bytes under its sanitized original name.
        if (ugcUserId != null) {
            ImageSecurityPayloadService.Payload securityPayload = imageSecurity.prepare(bytes, extension);
            String openId = userService.requireActiveUser(ugcUserId).getOpenId();
            wxContentSecurity.checkImage(securityPayload.bytes(), securityPayload.contentType(), openId);
        }

        String originalName = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "upload";
        String safeName = buildStorageName(originalName, extension);
        String contentType = contentType(extension);
        String url = storage.upload(bytes, safeName, contentType);
        if (ugcUserId != null) {
            try {
                ugcImageRegistry.register(ugcUserId, url);
            } catch (RuntimeException e) {
                deleteQuietly(url);
                throw new BizException(ResultCode.COMMON_SERVICE_UNAVAILABLE, "图片安全凭证登记失败，请重试");
            }
        }
        return new UploadResult(url, storagePath(url), originalName, bytes.length);
    }

    public void deleteQuietly(String url) {
        try {
            storage.delete(url);
        } catch (Exception e) {
            log.warn("[FILE-UPLOAD] 回滚删除失败 url={} cause={}", url, e.getMessage());
        }
    }

    private String buildStorageName(String originalName, String extension) {
        String base = originalName.replace('\\', '_').replace('/', '_');
        int dot = base.lastIndexOf('.');
        if (dot > 0) base = base.substring(0, dot);
        base = base.replaceAll("[^\\p{L}\\p{N}._-]", "_").replaceAll("_+", "_");
        base = base.replaceAll("^[._-]+|[._-]+$", "");
        if (base.isBlank()) base = "upload";
        if (base.length() > 80) base = base.substring(0, 80);
        return base + "_" + LocalDateTime.now().format(STAMP) + "_"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8) + "." + extension;
    }

    private String contentType(String extension) {
        return switch (extension) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "webp" -> "image/webp";
            case "bmp" -> "image/bmp";
            default -> "application/octet-stream";
        };
    }

    private String storagePath(String url) {
        try {
            URI uri = URI.create(url);
            return uri.isAbsolute() ? uri.getPath() : url;
        } catch (Exception ignored) {
            return url;
        }
    }

    public record UploadResult(String url, String path, String name, long size) {}
}
