package yunyu.jxforum.core;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * 冒烟测试：上下文能起来 + /api/hello 返回统一响应结构。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CoreServiceApplicationTests {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void contextLoads() {
    }

    @Test
    void helloEndpointReturnsUnifiedResponse() {
        String body = restTemplate.getForObject("http://127.0.0.1:" + port + "/api/hello", String.class);
        assertThat(body).contains("\"code\":\"SUCCESS\"");
        assertThat(body).contains("core-service");
    }
}
