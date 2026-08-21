package yunyu.jxforum.core.content.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import yunyu.jxforum.core.content.service.AuditDecision;
import yunyu.jxforum.core.content.service.FilterEngine;
import yunyu.jxforum.core.support.client.WxContentSecurityClient;
import yunyu.jxforum.core.support.config.SysConfigReader;

class ContentAuditServiceImplTest {

    @Test
    void disabledTextCheckSkipsWechatAndLocalFilter() {
        WxContentSecurityClient wx = mock(WxContentSecurityClient.class);
        FilterEngine filter = mock(FilterEngine.class);
        SysConfigReader config = mock(SysConfigReader.class);
        when(config.getBoolean("ugcTextCheckEnabled", true)).thenReturn(false);

        ContentAuditServiceImpl service = new ContentAuditServiceImpl(wx, filter, config);

        AuditDecision decision = service.audit("测试环境文本", "post", "openid");

        assertThat(decision.blocked()).isFalse();
        assertThat(decision.needReview()).isFalse();
        assertThat(decision.text()).isEqualTo("测试环境文本");
        verifyNoInteractions(wx, filter);
    }
}
