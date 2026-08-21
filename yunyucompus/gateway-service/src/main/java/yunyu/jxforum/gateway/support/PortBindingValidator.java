package yunyu.jxforum.gateway.support;

import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * 网关启动期端口绑定 fail-fast 校验。
 *
 * <p>网关不依赖 yunyu-common（避免引入 Servlet 栈），故此处单独放一份，逻辑与
 * common 中的 {@code PortBindingValidator} 一致：监听 {@link WebServerInitializedEvent}，
 * 端口为 0 时 {@code System.exit(1)} 阻断启动。配合 systemd 单元显式传 {@code --server.port=8080}。
 */
@Slf4j
@Component
public class PortBindingValidator implements ApplicationListener<WebServerInitializedEvent> {

    @Override
    public void onApplicationEvent(WebServerInitializedEvent event) {
        int port = event.getWebServer().getPort();
        if (port == 0) {
            log.error("🛑 网关监听端口为 0（极可能被环境变量 SERVER_PORT / SERVER__PORT 覆盖为随机端口），"
                    + "所有请求将无法被转发。请通过 --server.port=8080 或 GATEWAY_PORT 环境变量显式指定后重启。");
            System.exit(1);
        }
        log.info("[PORT] 网关已在端口 {} 正常绑定", port);
    }
}
