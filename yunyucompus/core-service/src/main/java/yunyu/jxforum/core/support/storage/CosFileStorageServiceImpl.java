package yunyu.jxforum.core.support.storage;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

import org.springframework.util.StringUtils;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.model.DeleteObjectRequest;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.region.Region;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.storage.FileStorageProperties;
import yunyu.jxforum.common.storage.FileStorageService;
import yunyu.jxforum.core.support.config.SysConfigReader;

/**
 * 腾讯云对象存储（COS）文件存储实现。
 * <p>凭据来自后台「系统配置」动态读取：{@link SysConfigReader} 读取 Redis {@code config:sysAll}
 * （cos_secret_id / cos_secret_key / cos_bucket / cos_region / cos_domain）。
 * <p>凭据一旦变化会<b>自动重建</b>客户端（内存缓存 + 指纹比对），后台改配置即时生效、无需重启。
 * <p>返回的 URL：{@code cos_domain}/{objectKey}；COS 凭据未配全时抛出 {@code IllegalStateException}，
 * 由上层 {@link RoutingFileStorageService} 回退到本地存储。
 */
@Slf4j
@RequiredArgsConstructor
public class CosFileStorageServiceImpl implements FileStorageService {

    private static final DateTimeFormatter DATE_DIR = DateTimeFormatter.ofPattern("yyyy/MM");

    private final SysConfigReader sysConfigReader;
    private final FileStorageProperties properties;

    /** 按 (secretId, secretKey, region, bucket) 指纹缓存 COS 客户端。 */
    private volatile COSClient client;
    private volatile String secretId;
    private volatile String secretKey;
    private volatile String region;
    private volatile String bucket;

    private String resolve(String key) {
        return sysConfigReader.getString(key, null);
    }

    private boolean configured() {
        return StringUtils.hasText(resolve("cosSecretId"))
                && StringUtils.hasText(resolve("cosSecretKey"))
                && StringUtils.hasText(resolve("cosBucket"))
                && StringUtils.hasText(resolve("cosRegion"))
                && StringUtils.hasText(resolve("cosDomain"));
    }

    private COSClient client() {
        String sid = resolve("cosSecretId");
        String sk = resolve("cosSecretKey");
        String reg = resolve("cosRegion");
        String bk = resolve("cosBucket");
        if (!StringUtils.hasText(sid) || !StringUtils.hasText(sk)
                || !StringUtils.hasText(reg) || !StringUtils.hasText(bk)) {
            throw new IllegalStateException("COS 配置不完整：secret_id/secret_key/region/bucket 至少填全");
        }
        COSClient cached = this.client;
        if (cached != null && Objects.equals(sid, this.secretId) && Objects.equals(sk, this.secretKey)
                && Objects.equals(reg, this.region) && Objects.equals(bk, this.bucket)) {
            return cached;
        }
        synchronized (this) {
            // double-check：并发下仅重建一次
            if (this.client != null && Objects.equals(sid, this.secretId) && Objects.equals(sk, this.secretKey)
                    && Objects.equals(reg, this.region) && Objects.equals(bk, this.bucket)) {
                return this.client;
            }
            COSClient created = new COSClient(
                    new BasicCOSCredentials(sid, sk),
                    new ClientConfig(new Region(reg)));
            if (this.client != null) {
                this.client.shutdown();
            }
            this.client = created;
            this.secretId = sid;
            this.secretKey = sk;
            this.region = reg;
            this.bucket = bk;
            log.info("[FILE-STORAGE] COS 客户端已（重新）初始化 region={} bucket={}", reg, bk);
            return created;
        }
    }

    @Override
    public String upload(byte[] bytes, String originalFilename, String contentType) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("文件内容不能为空");
        }
        String cosDomain = resolve("cosDomain");
        if (!StringUtils.hasText(cosDomain)) {
            throw new IllegalStateException("COS 访问域名未配置（cos_domain）");
        }
        String dateSubDir = LocalDate.now().format(DATE_DIR);
        String fileName = safeLeafName(originalFilename);
        String objectKey = dateSubDir + "/" + fileName;

        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentLength(bytes.length);
        meta.setContentType(contentType == null ? "application/octet-stream" : contentType);

        COSClient cos = client();
        cos.putObject(new PutObjectRequest(bucket, objectKey, new ByteArrayInputStream(bytes), meta));
        String url = (cosDomain.endsWith("/") ? cosDomain : cosDomain + "/") + objectKey;
        log.info("[FILE-STORAGE] COS 上传成功 {} -> {}", originalFilename, url);
        return url;
    }

    @Override
    public void delete(String url) {
        if (url == null) {
            return;
        }
        String cosDomain = resolve("cosDomain");
        if (!StringUtils.hasText(cosDomain) || !url.startsWith(cosDomain)) {
            return;
        }
        String objectKey = url.substring(cosDomain.length());
        while (objectKey.startsWith("/")) {
            objectKey = objectKey.substring(1);
        }
        if (objectKey.isEmpty()) {
            return;
        }
        try {
            COSClient cos = client();
            cos.deleteObject(new DeleteObjectRequest(bucket, objectKey));
        } catch (Exception e) {
            log.warn("[FILE-STORAGE] COS 删除文件失败 key={} cause={}", objectKey, e.getMessage());
        }
    }

    /** COS 是否具备完整可用的凭据（供路由判断是否启用）。 */
    public boolean isConfigured() {
        return configured();
    }

    private String safeLeafName(String filename) {
        if (!StringUtils.hasText(filename) || filename.contains("..")
                || filename.contains("/") || filename.contains("\\")) {
            throw new IllegalArgumentException("非法文件名");
        }
        return filename;
    }
}
