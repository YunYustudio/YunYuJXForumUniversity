package yunyu.jxforum.digital.sysconfig.service;

import java.util.Map;

import yunyu.jxforum.digital.sysconfig.dto.SysConfigUpdateRequest;
import yunyu.jxforum.digital.sysconfig.vo.SysConfigAdminVO;
import yunyu.jxforum.digital.sysconfig.vo.SysConfigPublicVO;

/**
 * 系统配置服务。
 * <p>单例行（id=1）主写 digital 库；每次变更后把非密钥字段以 Hash 写入 Redis {@code config:sysAll}，
 * 供 core-service 只读（见 core SysConfigReader）。core 读不到配置时回退默认值，不阻塞主链路。
 */
public interface SysConfigService {

    /** 公开配置（用户端只读子集）。 */
    SysConfigPublicVO publicConfig();

    /** 内部配置（非密钥字段全量，供 core 经 internal 读取；core 实际读 Redis 缓存）。 */
    Map<String, Object> internalConfig();

    /** 后台维护配置（管理端读写字段，不含密钥类字段）。 */
    SysConfigAdminVO adminConfig();

    /** 后台维护配置：更新 DB + 刷新 Redis 缓存。 */
    void adminUpdate(SysConfigUpdateRequest request);

    /** 刷新 Redis 缓存（加载或创建默认行后写 Hash）。启动与变更时调用。 */
    void refreshCache();
}
