package yunyu.jxforum.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * JX蕴宇高校论坛 · 统一入口网关（:8080）。
 * <p>静态路由指向固定端口，不引入注册中心（ADR-002）。
 */
@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
