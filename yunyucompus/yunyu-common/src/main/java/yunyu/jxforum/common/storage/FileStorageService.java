package yunyu.jxforum.common.storage;

/**
 * 文件存储服务抽象（本地存储 / 对象存储 COS 等）。
 * <p>架构文档 7.2 提到的 FileStorageService，用于头像、帖子图片等文件上传。
 */
public interface FileStorageService {

    /**
     * 上传文件，返回可访问的相对 URL 路径。
     *
     * @param bytes            文件内容
     * @param originalFilename 原始文件名（用于提取扩展名）
     * @param contentType      MIME 类型
     * @return 可访问的 URL 路径（如 /uploads/2026/08/xxxx.jpg）
     */
    String upload(byte[] bytes, String originalFilename, String contentType);

    /**
     * 根据 URL 路径删除文件。
     *
     * @param url upload 返回的 URL 路径
     */
    void delete(String url);
}
