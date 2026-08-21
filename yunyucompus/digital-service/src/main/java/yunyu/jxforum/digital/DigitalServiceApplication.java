package yunyu.jxforum.digital;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * digital-service（Jar B，:4502）。
 * <p>辅助能力服务：成长 / 营销 / 消息 / 运营配置 / 管理后台 RBAC，连接 {@code YunYu_compus_digital}（17 张表）。
 */
@SpringBootApplication(scanBasePackages = {"yunyu.jxforum.digital", "yunyu.jxforum.common"})
@MapperScan("yunyu.jxforum.digital.**.mapper")
@EnableScheduling
public class DigitalServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(DigitalServiceApplication.class, args);
    }
}
