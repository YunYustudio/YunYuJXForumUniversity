package yunyu.jxforum.core;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * core-service（Jar A，:4501）。
 * <p>主链路服务：用户 → 发帖/跑腿 → 支付 → 完成，连接 {@code YunYu_compus_core}（20 张表）。
 * <p>代码按业务域分包（user / school / social / post / comment / content / board / report / errand / runner），
 * 故 Mapper 扫描使用 {@code yunyu.jxforum.core.**.mapper} 通配。
 */
@SpringBootApplication(scanBasePackages = {"yunyu.jxforum.core", "yunyu.jxforum.common"})
@MapperScan("yunyu.jxforum.core.**.mapper")
@EnableScheduling
public class CoreServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoreServiceApplication.class, args);
    }
}
