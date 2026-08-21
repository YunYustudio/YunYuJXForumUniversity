package yunyu.jxforum.core.support.controller;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.common.storage.FileStorageProperties;
import yunyu.jxforum.common.storage.FileStorageService;
import yunyu.jxforum.core.support.client.WxContentSecurityClient;
import yunyu.jxforum.core.support.service.ImageSecurityPayloadService;
import yunyu.jxforum.core.support.service.UploadService;
import yunyu.jxforum.core.support.service.UgcImageRegistry;
import yunyu.jxforum.core.user.entity.User;
import yunyu.jxforum.core.user.service.UserService;

class FileUploadControllerTest {

    @Test
    void blockedImageIsNeverPersisted() throws Exception {
        FileStorageService storage = mock(FileStorageService.class);
        ImageSecurityPayloadService payloadService = new ImageSecurityPayloadService();
        WxContentSecurityClient securityClient = mock(WxContentSecurityClient.class);
        UserService userService = mock(UserService.class);
        User user = new User();
        user.setOpenId("openid-1");
        when(userService.requireActiveUser(1L)).thenReturn(user);

        UploadService uploadService = new UploadService(storage, new FileStorageProperties(),
                payloadService, securityClient, userService, mock(UgcImageRegistry.class));
        FileUploadController controller = new FileUploadController(uploadService);
        MockMultipartFile file = new MockMultipartFile("file", "ugc.png", "image/png", png());
        org.mockito.Mockito.doThrow(BizException.of(ResultCode.BIZ_IMAGE_BLOCKED))
                .when(securityClient).checkImage(any(), anyString(), anyString());

        assertThatThrownBy(() -> controller.upload(1L, file))
                .isInstanceOf(BizException.class)
                .extracting("code")
                .isEqualTo("BIZ_IMAGE_BLOCKED");
        verify(storage, never()).upload(any(), anyString(), anyString());
    }

    private byte[] png() throws Exception {
        BufferedImage image = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }
}
