package yunyu.jxforum.core.support.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.support.config.SysConfigReader;

class WxContentSecurityClientImplTest {

    @Test
    void strictModeRejectsWhenWechatCredentialsAreMissing() {
        WxProperties properties = enabledProperties(true);
        WxContentSecurityClientImpl client = new WxContentSecurityClientImpl(
                properties, mock(StringRedisTemplate.class), emptyConfigReader());

        assertThatThrownBy(() -> client.checkText("待审核文本", "openid"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("内容安全检测暂不可用");
    }

    @Test
    void nonStrictModeFallsBackWhenWechatCredentialsAreMissing() {
        WxProperties properties = enabledProperties(false);
        WxContentSecurityClientImpl client = new WxContentSecurityClientImpl(
                properties, mock(StringRedisTemplate.class), emptyConfigReader());

        assertThat(client.checkText("待审核文本", "openid"))
                .isEqualTo(WxContentSecurityClient.Suggest.PASS);
    }

    @Test
    void imageRiskResponseMapsToBlockedBusinessError() {
        WxContentSecurityClientImpl client = new WxContentSecurityClientImpl(
                new WxProperties(), mock(StringRedisTemplate.class), emptyConfigReader());

        assertThatThrownBy(() -> client.parseImage(Map.of("errcode", 87014, "errmsg", "risky content")))
                .isInstanceOf(BizException.class)
                .extracting("code")
                .isEqualTo("BIZ_IMAGE_BLOCKED");
    }

    @Test
    void imageSizeLimitResponseFallsBackEvenInStrictMode() {
        WxProperties properties = enabledProperties(true);
        WxContentSecurityClientImpl client = new WxContentSecurityClientImpl(
                properties, mock(StringRedisTemplate.class), emptyConfigReader());

        client.parseImage(Map.of("errcode", 40006, "errmsg", "media size out of limit"));
    }

    @Test
    void textSwitchOffBypassesStrictModeAndMissingCredentials() {
        WxProperties properties = enabledProperties(true);
        SysConfigReader reader = mock(SysConfigReader.class);
        when(reader.getBoolean("ugcTextCheckEnabled", true)).thenReturn(false);
        WxContentSecurityClientImpl client = new WxContentSecurityClientImpl(
                properties, mock(StringRedisTemplate.class), reader);

        assertThat(client.checkText("待审核文本", "openid"))
                .isEqualTo(WxContentSecurityClient.Suggest.PASS);
    }

    @Test
    void imageSwitchOffBypassesStrictModeAndMissingCredentials() {
        WxProperties properties = enabledProperties(true);
        SysConfigReader reader = mock(SysConfigReader.class);
        when(reader.getBoolean("ugcImageCheckEnabled", true)).thenReturn(false);
        WxContentSecurityClientImpl client = new WxContentSecurityClientImpl(
                properties, mock(StringRedisTemplate.class), reader);

        client.checkImage(new byte[] { 1 }, "image/jpeg", "openid");
    }

    @Test
    void globalSwitchOffOverridesEnabledRuntimeSwitches() {
        WxProperties properties = enabledProperties(true);
        properties.setContentSecurityEnabled(false);
        SysConfigReader reader = mock(SysConfigReader.class);
        WxContentSecurityClientImpl client = new WxContentSecurityClientImpl(
                properties, mock(StringRedisTemplate.class), reader);

        assertThat(client.checkText("待审核文本", "openid"))
                .isEqualTo(WxContentSecurityClient.Suggest.PASS);
        client.checkImage(new byte[] { 1 }, "image/jpeg", "openid");
    }

    private SysConfigReader emptyConfigReader() {
        return new SysConfigReader(mock(StringRedisTemplate.class), new ObjectMapper());
    }

    private WxProperties enabledProperties(boolean strict) {
        WxProperties properties = new WxProperties();
        properties.setContentSecurityEnabled(true);
        properties.setContentSecurityStrict(strict);
        return properties;
    }
}
