package yunyu.jxforum.digital.sysconfig.service.impl;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.constant.CommonConstants;
import yunyu.jxforum.common.security.ConfigAesCipher;
import yunyu.jxforum.digital.sysconfig.dto.SysConfigUpdateRequest;
import yunyu.jxforum.digital.sysconfig.entity.SysConfig;
import yunyu.jxforum.digital.sysconfig.mapper.SysConfigMapper;
import yunyu.jxforum.digital.sysconfig.service.SysConfigService;
import yunyu.jxforum.digital.sysconfig.vo.SysConfigAdminVO;
import yunyu.jxforum.digital.sysconfig.vo.SysConfigPublicVO;

/**
 * 系统配置服务实现。
 * <p>密钥类字段（app_secret / pay_* / cos_secret_*）绝不写入 Redis 缓存。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SysConfigServiceImpl implements SysConfigService {

    private final SysConfigMapper sysConfigMapper;
    private final StringRedisTemplate stringRedisTemplate;
    private final ConfigAesCipher configAesCipher;

    /**
     * 密钥字段白名单（不进 Redis）。
     * <p>注意：COS SecretId/SecretKey 按「后台可配、真能生效」策略写入缓存供 core 文件上传读取；
     * app_secret / pay_* 仍属强密钥，绝不入缓存。
     */
    @Override
    public SysConfigPublicVO publicConfig() {
        return SysConfigPublicVO.of(loadOrCreate());
    }

    @Override
    public Map<String, Object> internalConfig() {
        SysConfig c = loadOrCreate();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("storageType", c.getStorageType());
        map.put("imageCompressEnabled", c.getImageCompressEnabled());
        map.put("imageCompressQuality", c.getImageCompressQuality());
        map.put("appId", c.getAppId());
        map.put("payMchId", c.getPayMchId());
        map.put("payNotifyUrl", c.getPayNotifyUrl());
        map.put("payRefundNotifyUrl", c.getPayRefundNotifyUrl());
        map.put("errandCommissionEnabled", c.getErrandCommissionEnabled());
        map.put("errandCommissionRate", c.getErrandCommissionRate());
        map.put("errandCouponWaiverEnabled", c.getErrandCouponWaiverEnabled());
        map.put("ugcTextCheckEnabled", c.getUgcTextCheckEnabled());
        map.put("ugcImageCheckEnabled", c.getUgcImageCheckEnabled());
        map.put("maintenanceStatus", c.getMaintenanceStatus());
        map.put("maintenanceNotice", c.getMaintenanceNotice());
        map.put("brandName", c.getBrandName());
        map.put("logoUrl", c.getLogoUrl());
        return map;
    }

    @Override
    public SysConfigAdminVO adminConfig() {
        return SysConfigAdminVO.of(loadOrCreate());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminUpdate(SysConfigUpdateRequest request) {
        SysConfig existing = loadOrCreate();
        SysConfig patch = new SysConfig();
        patch.setId(existing.getId());
        if (request.getStorageType() != null) {
            patch.setStorageType(request.getStorageType());
        }
        if (request.getLocalPath() != null) {
            patch.setLocalPath(request.getLocalPath());
        }
        if (request.getCosBucket() != null) {
            patch.setCosBucket(request.getCosBucket());
        }
        if (request.getCosRegion() != null) {
            patch.setCosRegion(request.getCosRegion());
        }
        if (request.getCosDomain() != null) {
            patch.setCosDomain(request.getCosDomain());
        }
        // COS 密钥按后台可配处理；留空(空串/掩码)时保持不变，避免误覆盖已配置值
        if (request.getCosSecretId() != null && !request.getCosSecretId().isBlank()) {
            patch.setCosSecretId(request.getCosSecretId());
        }
        if (request.getCosSecretKey() != null && !request.getCosSecretKey().isBlank()) {
            patch.setCosSecretKey(request.getCosSecretKey());
        }
        if (hasText(request.getAppId())) patch.setAppId(request.getAppId().trim());
        if (hasText(request.getAppSecret())) patch.setAppSecret(configAesCipher.encrypt(request.getAppSecret().trim()));
        if (hasText(request.getPayMchId())) patch.setPayMchId(request.getPayMchId().trim());
        if (hasText(request.getPayPrivateKey())) patch.setPayPrivateKey(configAesCipher.encrypt(normalizePem(request.getPayPrivateKey())));
        if (hasText(request.getPayPublicKey())) patch.setPayPublicKey(configAesCipher.encrypt(normalizePem(request.getPayPublicKey())));
        if (hasText(request.getPayCertId())) patch.setPayCertId(request.getPayCertId().trim());
        if (hasText(request.getPayApiV3Key())) patch.setPayApiV3Key(configAesCipher.encrypt(request.getPayApiV3Key().trim()));
        if (hasText(request.getPayNotifyUrl())) patch.setPayNotifyUrl(normalizeHttpsBase(request.getPayNotifyUrl()));
        if (hasText(request.getPayRefundNotifyUrl())) {
            patch.setPayRefundNotifyUrl(normalizeHttpsUrl(request.getPayRefundNotifyUrl(), "退款回调地址"));
        }
        if (request.getImageCompressEnabled() != null) {
            patch.setImageCompressEnabled(request.getImageCompressEnabled());
        }
        if (request.getImageCompressQuality() != null) {
            patch.setImageCompressQuality(request.getImageCompressQuality());
        }
        if (request.getErrandCommissionEnabled() != null) {
            patch.setErrandCommissionEnabled(request.getErrandCommissionEnabled());
        }
        if (request.getErrandCommissionRate() != null) {
            patch.setErrandCommissionRate(request.getErrandCommissionRate());
        }
        if (request.getErrandCouponWaiverEnabled() != null) {
            patch.setErrandCouponWaiverEnabled(request.getErrandCouponWaiverEnabled());
        }
        if (request.getUgcTextCheckEnabled() != null) {
            patch.setUgcTextCheckEnabled(request.getUgcTextCheckEnabled());
        }
        if (request.getUgcImageCheckEnabled() != null) {
            patch.setUgcImageCheckEnabled(request.getUgcImageCheckEnabled());
        }
        if (request.getMaintenanceStatus() != null) {
            patch.setMaintenanceStatus(request.getMaintenanceStatus());
        }
        if (request.getMaintenanceNotice() != null) {
            patch.setMaintenanceNotice(request.getMaintenanceNotice());
        }
        if (hasText(request.getBrandName())) patch.setBrandName(request.getBrandName().trim());
        if (request.getLogoUrl() != null) {
            patch.setLogoUrl(request.getLogoUrl().trim());
        }
        patch.setUpdatedAt(Instant.now().toEpochMilli());
        sysConfigMapper.updateById(patch);
        // 缓存刷新放到事务提交后执行：避免事务回滚后缓存已写入新值、DB 仍是旧值的不一致
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                refreshCache();
            }
        });
        log.info("[SYS-CONFIG] 配置已更新，待事务提交后刷新缓存");
    }

    @Override
    public void refreshCache() {
        try {
            SysConfig c = loadOrCreate();
            Map<String, String> hash = toCacheHash(c);
            stringRedisTemplate.delete(CommonConstants.CACHE_SYS_CONFIG);
            if (!hash.isEmpty()) {
                stringRedisTemplate.opsForHash().putAll(CommonConstants.CACHE_SYS_CONFIG, hash);
            }
            log.info("[SYS-CONFIG] 缓存已刷新 key={} fields={}", CommonConstants.CACHE_SYS_CONFIG, hash.size());
        } catch (Exception e) {
            log.warn("[SYS-CONFIG] 刷新缓存失败（不影响启动）cause={}", e.getMessage());
        }
    }

    private SysConfig loadOrCreate() {
        SysConfig c = sysConfigMapper.selectById(1L);
        if (c == null) {
            c = new SysConfig();
            c.setStorageType("local");
            c.setImageCompressEnabled(true);
            c.setImageCompressQuality(80);
            c.setErrandCommissionEnabled(true);
            c.setErrandCommissionRate(5);
            c.setErrandCouponWaiverEnabled(false);
            c.setUgcTextCheckEnabled(true);
            c.setUgcImageCheckEnabled(true);
            c.setMaintenanceStatus(false);
            c.setCreatedAt(Instant.now().toEpochMilli());
            c.setUpdatedAt(Instant.now().toEpochMilli());
            sysConfigMapper.insert(c);
            c = sysConfigMapper.selectById(1L);
        }
        return c;
    }

    private Map<String, String> toCacheHash(SysConfig c) {
        Map<String, String> map = new LinkedHashMap<>();
        put(map, "storageType", c.getStorageType());
        put(map, "localPath", c.getLocalPath());
        put(map, "cosBucket", c.getCosBucket());
        put(map, "cosRegion", c.getCosRegion());
        put(map, "cosDomain", c.getCosDomain());
        put(map, "cosSecretId", c.getCosSecretId());
        put(map, "cosSecretKey", c.getCosSecretKey());
        put(map, "imageCompressEnabled", boolToInt(c.getImageCompressEnabled()));
        put(map, "imageCompressQuality", c.getImageCompressQuality());
        put(map, "appId", c.getAppId());
        put(map, "payMchId", c.getPayMchId());
        // Payment secrets remain encrypted in Redis and are decrypted only inside core-service memory.
        put(map, "appSecretEncrypted", c.getAppSecret());
        put(map, "payPrivateKeyEncrypted", c.getPayPrivateKey());
        put(map, "payPublicKeyEncrypted", c.getPayPublicKey());
        put(map, "payCertId", c.getPayCertId());
        put(map, "payApiV3KeyEncrypted", c.getPayApiV3Key());
        put(map, "payNotifyUrl", c.getPayNotifyUrl());
        put(map, "payRefundNotifyUrl", c.getPayRefundNotifyUrl());
        put(map, "errandCommissionEnabled", boolToInt(c.getErrandCommissionEnabled()));
        put(map, "errandCommissionRate", c.getErrandCommissionRate());
        put(map, "errandCouponWaiverEnabled", boolToInt(c.getErrandCouponWaiverEnabled()));
        put(map, "ugcTextCheckEnabled", boolToInt(c.getUgcTextCheckEnabled()));
        put(map, "ugcImageCheckEnabled", boolToInt(c.getUgcImageCheckEnabled()));
        put(map, "maintenanceStatus", boolToInt(c.getMaintenanceStatus()));
        put(map, "maintenanceNotice", c.getMaintenanceNotice());
        put(map, "brandName", c.getBrandName());
        put(map, "logoUrl", c.getLogoUrl());
        return map;
    }

    private void put(Map<String, String> map, String field, Object value) {
        map.put(field, value == null ? "" : String.valueOf(value));
    }

    private boolean hasText(String value) {
        return org.springframework.util.StringUtils.hasText(value);
    }

    private String normalizePem(String value) {
        return value.replace("\\n", "\n").replace("\r", "").trim();
    }

    private String normalizeHttpsBase(String value) {
        String result = normalizeHttpsUrl(value, "支付回调基址");
        return result.endsWith("/") ? result.substring(0, result.length() - 1) : result;
    }

    private String normalizeHttpsUrl(String value, String label) {
        String result = value.trim();
        if (!result.startsWith("https://")) {
            throw new IllegalArgumentException(label + "必须使用 https://");
        }
        return result;
    }

    private String boolToInt(Boolean b) {
        return Boolean.TRUE.equals(b) ? "1" : "0";
    }
}
