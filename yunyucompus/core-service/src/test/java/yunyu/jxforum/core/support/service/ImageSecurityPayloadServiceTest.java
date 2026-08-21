package yunyu.jxforum.core.support.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import yunyu.jxforum.common.exception.BizException;

class ImageSecurityPayloadServiceTest {

    private final ImageSecurityPayloadService service = new ImageSecurityPayloadService();

    @Test
    void preparesLargePngWithinWechatLimits() throws Exception {
        BufferedImage image = new BufferedImage(1800, 2400, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                image.setRGB(x, y, new Color(x % 256, y % 256, (x + y) % 256).getRGB());
            }
        }
        ByteArrayOutputStream source = new ByteArrayOutputStream();
        ImageIO.write(image, "png", source);

        ImageSecurityPayloadService.Payload payload = service.prepare(source.toByteArray(), "png");
        BufferedImage checked = ImageIO.read(new ByteArrayInputStream(payload.bytes()));

        assertThat(payload.contentType()).isEqualTo("image/jpeg");
        assertThat(payload.bytes().length).isLessThanOrEqualTo(ImageSecurityPayloadService.MAX_BYTES);
        assertThat(checked.getWidth()).isLessThanOrEqualTo(750);
        assertThat(checked.getHeight()).isLessThanOrEqualTo(1334);
    }

    @Test
    void rejectsOversizedGifThatCannotBeSafelyFlattened() {
        byte[] gif = new byte[ImageSecurityPayloadService.MAX_BYTES + 1];
        assertThatThrownBy(() -> service.prepare(gif, "gif"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("GIF");
    }
}
