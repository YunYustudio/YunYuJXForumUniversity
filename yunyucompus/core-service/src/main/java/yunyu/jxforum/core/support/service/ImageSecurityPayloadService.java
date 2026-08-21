package yunyu.jxforum.core.support.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Iterator;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import org.springframework.stereotype.Service;

import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;

/** 将上传图片规范化为微信 imgSecCheck 可接受的 JPEG 检测副本。 */
@Service
public class ImageSecurityPayloadService {

    public static final int MAX_BYTES = 1024 * 1024;
    private static final int MAX_WIDTH = 750;
    private static final int MAX_HEIGHT = 1334;

    public Payload prepare(byte[] source, String extension) {
        if ("gif".equals(extension)) {
            if (source.length > MAX_BYTES) {
                throw BizException.of(ResultCode.BIZ_FILE_TOO_LARGE, "GIF 图片超过微信安全检测 1MB 限制");
            }
            return new Payload(source, "image/gif", "security.gif");
        }
        try {
            BufferedImage input = ImageIO.read(new ByteArrayInputStream(source));
            if (input == null) {
                throw BizException.of(ResultCode.BIZ_FILE_TYPE_NOT_ALLOWED, "图片格式无法进行安全检测");
            }
            double scale = Math.min(1D, Math.min((double) MAX_WIDTH / input.getWidth(),
                    (double) MAX_HEIGHT / input.getHeight()));
            BufferedImage current = render(input, scale);
            for (float quality = 0.85F; quality >= 0.4F; quality -= 0.1F) {
                byte[] encoded = encodeJpeg(current, quality);
                if (encoded.length <= MAX_BYTES) {
                    return new Payload(encoded, "image/jpeg", "security.jpg");
                }
            }
            current = render(current, 0.75D);
            byte[] encoded = encodeJpeg(current, 0.4F);
            if (encoded.length <= MAX_BYTES) {
                return new Payload(encoded, "image/jpeg", "security.jpg");
            }
            throw BizException.of(ResultCode.BIZ_FILE_TOO_LARGE, "图片无法压缩到微信安全检测限制以内");
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw BizException.of(ResultCode.BIZ_FILE_TYPE_NOT_ALLOWED, "图片格式无法进行安全检测");
        }
    }

    private BufferedImage render(BufferedImage source, double scale) {
        int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }

    private byte[] encodeJpeg(BufferedImage image, float quality) throws Exception {
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            throw new IllegalStateException("JPEG writer unavailable");
        }
        ImageWriter writer = writers.next();
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             ImageOutputStream imageOut = ImageIO.createImageOutputStream(out)) {
            writer.setOutput(imageOut);
            ImageWriteParam params = writer.getDefaultWriteParam();
            params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            params.setCompressionQuality(quality);
            writer.write(null, new IIOImage(image, null, null), params);
            return out.toByteArray();
        } finally {
            writer.dispose();
        }
    }

    public record Payload(byte[] bytes, String contentType, String filename) {}
}
