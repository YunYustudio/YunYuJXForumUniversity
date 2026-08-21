package yunyu.jxforum.common.support;

import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * 启动期端口绑定 fail-fast 校验。
 *
 * <p>本机/CI 环境有时会注入 {@code SERVER__PORT=0} 之类环境变量，在 Spring relaxed binding
 * 下其优先级高于 yml 的 {@code server.port}，导致服务以<b>随机端口</b>启动——网关按固定端口
 * 转发会全线 500，且服务间调用也会全部失败。
 *
 * <p>这里监听 {@link WebServerInitializedEvent}（servlet / reactive 通用基类），一旦拿到端口为 0，
 * 立刻 {@code System.exit(1)} 阻断启动，与 {@code SecurityStartupValidator} 同源 fail-fast。
 * 同时部署侧 systemd 单元已显式传 {@code --server.port}，形成双重防御。
 */
@Slf4j
@Component
public class PortBindingValidator implements ApplicationListener<WebServerInitializedEvent> {

    @Override
    public void onApplicationEvent(WebServerInitializedEvent event) {
        int port = event.getWebServer().getPort();
        if (port == 0) {
            log.error("🛑 应用监听端口为 0（极可能被环境变量 SERVER_PORT / SERVER__PORT 覆盖为随机端口），"
                    + "网关将无法正确转发、服务间调用也会全部失败。请通过 --server.port 或对应 *_PORT 环境变量"
                    + "显式指定固定端口后重启。");
            System.exit(1);
        }
        log.info("[PORT] 服务已在端口 {} 正常绑定（{}）", port, event.getApplicationContext().getApplicationName());
    }
}
