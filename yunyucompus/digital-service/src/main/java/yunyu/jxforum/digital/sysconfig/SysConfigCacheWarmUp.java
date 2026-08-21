package yunyu.jxforum.digital.sysconfig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import yunyu.jxforum.digital.sysconfig.service.SysConfigService;

/**
 * 启动后预热系统配置缓存：把 {@code sysAll_config} 非密钥字段写入 Redis {@code config:sysAll}，
 * 供 core-service 只读（core 不跨库查 digital）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SysConfigCacheWarmUp implements CommandLineRunner {

    private final SysConfigService sysConfigService;

    @Override
    public void run(String... args) {
        sysConfigService.refreshCache();
    }
}
