package yunyu.jxforum.digital.admin.service.impl;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.common.security.JwtTokenProvider;
import yunyu.jxforum.digital.admin.dto.AdminLoginRequest;
import yunyu.jxforum.digital.admin.dto.AdminPasswordChangeRequest;
import yunyu.jxforum.digital.admin.entity.AdminRole;
import yunyu.jxforum.digital.admin.entity.AdminUser;
import yunyu.jxforum.digital.admin.mapper.AdminUserMapper;
import yunyu.jxforum.digital.admin.service.AdminAuthService;
import yunyu.jxforum.digital.admin.service.AdminRoleService;
import yunyu.jxforum.digital.admin.support.AdminProperties;
import yunyu.jxforum.digital.admin.support.PermissionCodec;
import yunyu.jxforum.digital.admin.vo.AdminLoginVO;
import yunyu.jxforum.digital.admin.vo.AdminRoleVO;
import yunyu.jxforum.digital.admin.vo.AdminUserVO;

/**
 * 管理后台登录实现。
 * <p>安全约定：
 * <ol>
 *   <li>密码 bcrypt 比对，用户名不存在与密码错误返回同一提示，避免账号枚举；</li>
 *   <li>登录失败按用户名计数（Redis），超过阈值锁定；Redis 不可用时降级为不限流，不阻断登录；</li>
 *   <li>签发的 JWT 携带 {@code role}（角色 key）与 {@code type=admin}，有效期默认 2 小时。</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuthServiceImpl implements AdminAuthService {

    private static final String FAIL_KEY_PREFIX = "admin:login:fail:";

    private final AdminUserMapper adminUserMapper;
    private final AdminRoleService roleService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final AdminProperties adminProperties;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminLoginVO login(AdminLoginRequest request, String clientIp) {
        String username = request.getUsername().trim();
        ensureNotLocked(username);

        AdminUser user = adminUserMapper.selectForLogin(username);
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            int fails = recordFailure(username);
            log.warn("管理后台登录失败 username={} ip={} fails={}", username, clientIp, fails);
            throw BizException.of(ResultCode.AUTH_TOKEN_INVALID, "用户名或密码错误");
        }
        if (!"active".equals(user.getStatus())) {
            throw BizException.of(ResultCode.AUTH_ACCOUNT_DISABLED);
        }
        AdminRole role = roleService.requireEntity(user.getRoleId());
        if (!"active".equals(role.getStatus())) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN, "角色已停用，请联系超级管理员");
        }
        clearFailure(username);

        long now = Instant.now().toEpochMilli();
        user.setLastLoginAt(now);
        user.setUpdatedAt(now);
        AdminUser touch = new AdminUser();
        touch.setId(user.getId());
        touch.setLastLoginAt(now);
        touch.setUpdatedAt(now);
        adminUserMapper.updateById(touch);

        return buildLoginVO(user, role, true);
    }

    @Override
    public AdminLoginVO profile(Long adminId) {
        AdminUser user = adminUserMapper.selectById(adminId);
        if (user == null || user.getDeletedAt() != null) {
            throw BizException.of(ResultCode.AUTH_TOKEN_INVALID);
        }
        AdminRole role = roleService.requireEntity(user.getRoleId());
        return buildLoginVO(user, role, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long adminId, AdminPasswordChangeRequest request) {
        AdminUser user = adminUserMapper.selectById(adminId);
        if (user == null || user.getDeletedAt() != null) {
            throw BizException.of(ResultCode.AUTH_TOKEN_INVALID);
        }
        AdminUser withHash = adminUserMapper.selectForLogin(user.getUsername());
        if (withHash == null || !passwordEncoder.matches(request.getOldPassword(), withHash.getPasswordHash())) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "原密码不正确");
        }
        AdminUser update = new AdminUser();
        update.setId(adminId);
        update.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        // 改密后清除强制改密标记
        update.setMustChangePassword(false);
        update.setUpdatedAt(Instant.now().toEpochMilli());
        adminUserMapper.updateById(update);
    }

    private AdminLoginVO buildLoginVO(AdminUser user, AdminRole role, boolean issueToken) {
        AdminRoleVO roleVO = AdminRoleVO.of(role);
        List<String> permissions = PermissionCodec.decode(role.getPermissions());
        AdminLoginVO vo = new AdminLoginVO();
        vo.setAdmin(AdminUserVO.of(user, roleVO));
        vo.setRoleKey(role.getRoleKey());
        vo.setPermissions(permissions);
        vo.setMustChangePassword(Boolean.TRUE.equals(user.getMustChangePassword()));
        if (issueToken) {
            long ttl = adminProperties.getTokenTtl();
            Map<String, Object> claims = new HashMap<>(8);
            claims.put("role", role.getRoleKey());
            claims.put("type", "admin");
            claims.put("username", user.getUsername());
            // 强制改密标记写入 JWT：种子管理员首启未改密时，拦截器将阻止除改密外的所有后台操作
            claims.put("mustChangePassword", Boolean.TRUE.equals(user.getMustChangePassword()));
            // 权限点写入 JWT（逗号分隔），供 core/digital 两个服务拦截器直接读取，免去每次查库
            claims.put("perms", String.join(",", permissions));
            vo.setToken(jwtTokenProvider.issue(String.valueOf(user.getId()), claims, ttl));
            vo.setExpireAt(Instant.now().toEpochMilli() + ttl);
        }
        return vo;
    }

    /* ---------------- 登录失败限流（Redis 不可用时静默降级） ---------------- */

    private void ensureNotLocked(String username) {
        Integer fails = readFailure(username);
        if (fails != null && fails >= adminProperties.getLoginFailLimit()) {
            throw BizException.of(ResultCode.COMMON_RATE_LIMITED, "登录失败次数过多，请稍后再试");
        }
    }

    private Integer readFailure(String username) {
        try {
            String value = stringRedisTemplate.opsForValue().get(FAIL_KEY_PREFIX + username);
            return StringUtils.hasText(value) ? Integer.valueOf(value) : null;
        } catch (Exception e) {
            return null;
        }
    }

    private int recordFailure(String username) {
        try {
            String key = FAIL_KEY_PREFIX + username;
            Long count = stringRedisTemplate.opsForValue().increment(key);
            if (count != null && count == 1L) {
                stringRedisTemplate.expire(key, Duration.ofSeconds(adminProperties.getLoginLockSeconds()));
            }
            return count == null ? 0 : count.intValue();
        } catch (Exception e) {
            return 0;
        }
    }

    private void clearFailure(String username) {
        try {
            stringRedisTemplate.delete(FAIL_KEY_PREFIX + username);
        } catch (Exception e) {
            log.debug("清理登录失败计数失败（Redis 不可用）: {}", e.getMessage());
        }
    }
}
