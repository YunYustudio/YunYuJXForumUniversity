package yunyu.jxforum.digital.admin.service.impl;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.digital.admin.dto.AdminUserCreateRequest;
import yunyu.jxforum.digital.admin.dto.AdminUserUpdateRequest;
import yunyu.jxforum.digital.admin.entity.AdminRole;
import yunyu.jxforum.digital.admin.entity.AdminUser;
import yunyu.jxforum.digital.admin.mapper.AdminRoleMapper;
import yunyu.jxforum.digital.admin.mapper.AdminUserMapper;
import yunyu.jxforum.digital.admin.service.AdminRoleService;
import yunyu.jxforum.digital.admin.service.AdminUserService;
import yunyu.jxforum.digital.admin.support.AdminConstants;
import yunyu.jxforum.digital.admin.vo.AdminRoleVO;
import yunyu.jxforum.digital.admin.vo.AdminUserVO;

/**
 * 管理员账号服务实现。
 * <p>密码始终 bcrypt 存储；列表出参批量回填角色信息，避免 N+1。
 */
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final AdminUserMapper adminUserMapper;
    private final AdminRoleMapper roleMapper;
    private final AdminRoleService roleService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<AdminUserVO> page(int page, int size, Long id, String keyword, String status) {
        Page<AdminUser> p = adminUserMapper.selectPage(Page.of(page, size),
                Wrappers.<AdminUser>lambdaQuery()
                        .isNull(AdminUser::getDeletedAt)
                        .eq(id != null, AdminUser::getId, id)
                        .eq(StringUtils.hasText(status), AdminUser::getStatus, status)
                        .and(StringUtils.hasText(keyword), w -> w
                                .like(AdminUser::getUsername, keyword)
                                .or().like(AdminUser::getDisplayName, keyword))
                        .orderByDesc(AdminUser::getId));
        List<AdminUser> records = p.getRecords();
        Map<Long, AdminRoleVO> roleMap = loadRoles(records);
        List<AdminUserVO> list = records.stream()
                .map(u -> AdminUserVO.of(u, roleMap.get(u.getRoleId())))
                .toList();
        return PageResult.of(list, p.getTotal(), page, size);
    }

    @Override
    public AdminUserVO detail(Long id) {
        AdminUser user = requireUser(id);
        return AdminUserVO.of(user, AdminRoleVO.of(roleMapper.selectById(user.getRoleId())));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserVO create(AdminUserCreateRequest request, String operatorRoleKey) {
        Long dup = adminUserMapper.selectCount(Wrappers.<AdminUser>lambdaQuery()
                .eq(AdminUser::getUsername, request.getUsername())
                .isNull(AdminUser::getDeletedAt));
        if (dup != null && dup > 0) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "用户名已存在");
        }
        AdminRole role = roleService.requireEntity(request.getRoleId());
        // 角色层级：仅超级管理员可创建超级管理员账号（纵深防御，不依赖权限点配置）
        if (AdminConstants.SUPER_ADMIN_ROLE_KEY.equals(role.getRoleKey())
                && !AdminConstants.SUPER_ADMIN_ROLE_KEY.equals(operatorRoleKey)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN, "仅超级管理员可创建超级管理员账号");
        }
        long now = Instant.now().toEpochMilli();
        AdminUser user = new AdminUser();
        user.setUsername(request.getUsername());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setDisplayName(StringUtils.hasText(request.getDisplayName())
                ? request.getDisplayName() : request.getUsername());
        user.setRoleId(role.getId());
        user.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : "active");
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        adminUserMapper.insert(user);
        return AdminUserVO.of(user, AdminRoleVO.of(role));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminUserVO update(Long id, AdminUserUpdateRequest request, String operatorRoleKey) {
        AdminUser user = requireUser(id);
        boolean targetIsSuper = isSuperAdminRole(user.getRoleId());
        boolean assigningSuper = false;
        if (request.getRoleId() != null && !request.getRoleId().equals(user.getRoleId())) {
            AdminRole newRole = roleService.requireEntity(request.getRoleId());
            assigningSuper = AdminConstants.SUPER_ADMIN_ROLE_KEY.equals(newRole.getRoleKey());
        }
        // 角色层级：涉及超级管理员账号（改角色 / 改状态 / 重置密码）或把他人提为超级管理员，
        // 仅超级管理员可执行；普通管理员（含 admin）只能维护非超级管理员账号的日常字段。
        if (!AdminConstants.SUPER_ADMIN_ROLE_KEY.equals(operatorRoleKey)
                && (targetIsSuper || assigningSuper)) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN, "涉及超级管理员的操作仅限超级管理员执行");
        }
        if (StringUtils.hasText(request.getDisplayName())) {
            user.setDisplayName(request.getDisplayName());
        }
        if (request.getRoleId() != null) {
            user.setRoleId(roleService.requireEntity(request.getRoleId()).getId());
        }
        if (StringUtils.hasText(request.getStatus())) {
            user.setStatus(request.getStatus());
        }
        if (StringUtils.hasText(request.getPassword())) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        }
        user.setUpdatedAt(Instant.now().toEpochMilli());
        adminUserMapper.updateById(user);
        return AdminUserVO.of(user, AdminRoleVO.of(roleMapper.selectById(user.getRoleId())));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id, Long operatorId, String operatorRoleKey) {
        if (operatorId != null && operatorId.equals(id)) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "不能删除当前登录账号");
        }
        AdminUser user = requireUser(id);
        // 超级管理员账号不可删除，杜绝任何角色删超管导致的后台失控
        if (isSuperAdminRole(user.getRoleId())) {
            throw BizException.of(ResultCode.AUTH_FORBIDDEN, "超级管理员账号不可删除");
        }
        long now = Instant.now().toEpochMilli();
        user.setDeletedAt(now);
        user.setUpdatedAt(now);
        user.setStatus("disabled");
        adminUserMapper.updateById(user);
    }

    /** 判断给定角色 ID 是否为超级管理员角色。 */
    private boolean isSuperAdminRole(Long roleId) {
        if (roleId == null) {
            return false;
        }
        AdminRole role = roleMapper.selectById(roleId);
        return role != null && AdminConstants.SUPER_ADMIN_ROLE_KEY.equals(role.getRoleKey());
    }

    private AdminUser requireUser(Long id) {
        AdminUser user = id == null ? null : adminUserMapper.selectById(id);
        if (user == null || user.getDeletedAt() != null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND, "管理员不存在");
        }
        return user;
    }

    private Map<Long, AdminRoleVO> loadRoles(List<AdminUser> users) {
        List<Long> roleIds = users.stream()
                .map(AdminUser::getRoleId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();
        if (roleIds.isEmpty()) {
            return Map.of();
        }
        return roleMapper.selectByIds(roleIds).stream()
                .map(AdminRoleVO::of)
                .collect(Collectors.toMap(AdminRoleVO::getId, Function.identity(), (a, b) -> a));
    }
}
