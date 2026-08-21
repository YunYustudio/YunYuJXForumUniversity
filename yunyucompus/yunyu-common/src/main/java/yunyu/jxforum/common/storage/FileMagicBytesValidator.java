package yunyu.jxforum.common.storage;

import java.util.Map;

/**
 * 文件头魔数校验工具。
 * <p>仅信任文件二进制内容，不信任客户端自报的 Content-Type 或扩展名。
 */
public final class FileMagicBytesValidator {

    private FileMagicBytesValidator() {
    }

    /** 扩展名 → 魔数前缀映射（小写扩展名）。 */
    private static final Map<String, byte[][]> MAGIC_BYTES = Map.of(
            "jpg",  new byte[][]{{ (byte) 0xFF, (byte) 0xD8, (byte) 0xFF }},
            "jpeg", new byte[][]{{ (byte) 0xFF, (byte) 0xD8, (byte) 0xFF }},
            "png",  new byte[][]{{ (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A }},
            "gif",  new byte[][]{{ 0x47, 0x49, 0x46, 0x38, 0x37, 0x61 }, { 0x47, 0x49, 0x46, 0x38, 0x39, 0x61 }},
            "webp", new byte[][]{{ 0x52, 0x49, 0x46, 0x46 }}
    );

    /**
     * 校验文件内容魔数是否匹配指定扩展名。
     *
     * @param bytes      文件内容（至少读取前 16 字节）
     * @param extension  服务端推导的扩展名（小写，无点）
     * @return true 如果魔数匹配
     */
    public static boolean validate(byte[] bytes, String extension) {
        if (bytes == null || bytes.length < 4 || extension == null) {
            return false;
        }
        byte[][] candidates = MAGIC_BYTES.get(extension.toLowerCase());
        if (candidates == null) {
            return false;
        }
        for (byte[] candidate : candidates) {
            if (startsWith(bytes, candidate)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 根据文件内容魔数推导扩展名（小写，无点）。
     *
     * @param bytes 文件内容
     * @return 扩展名，无法识别返回 null
     */
    public static String detectExtension(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return null;
        }
        for (Map.Entry<String, byte[][]> entry : MAGIC_BYTES.entrySet()) {
            for (byte[] candidate : entry.getValue()) {
                if (startsWith(bytes, candidate)) {
                    return entry.getKey();
                }
            }
        }
        return null;
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
