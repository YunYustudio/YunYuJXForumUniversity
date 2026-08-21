package yunyu.jxforum.digital.admin.service.impl;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.digital.admin.dto.AdminRoleCreateRequest;
import yunyu.jxforum.digital.admin.dto.AdminRoleUpdateRequest;
import yunyu.jxforum.digital.admin.entity.AdminRole;
import yunyu.jxforum.digital.admin.entity.AdminUser;
import yunyu.jxforum.digital.admin.mapper.AdminRoleMapper;
import yunyu.jxforum.digital.admin.mapper.AdminUserMapper;
import yunyu.jxforum.digital.admin.service.AdminRoleService;
import yunyu.jxforum.digital.admin.support.AdminConstants;
import yunyu.jxforum.digital.admin.support.PermissionCodec;
import yunyu.jxforum.digital.admin.support.AdminPermissionCatalog;
import yunyu.jxforum.digital.admin.vo.AdminRoleVO;

/**
 * 角色权限服务实现。
 * <p>内置角色（{@code is_system=1}）保护：不可删除、不可禁用，仅允许改名称/描述/权限。
 */
@Service
@RequiredArgsConstructor
public class AdminRoleServiceImpl implements AdminRoleService {

    private final AdminRoleMapper roleMapper;
    private final AdminUserMapper adminUserMapper;

    @Override
    public PageResult<AdminRoleVO> page(int page, int size, String status) {
        Page<AdminRole> p = roleMapper.selectPage(Page.of(page, size),
                Wrappers.<AdminRole>lambdaQuery()
                        .eq(StringUtils.hasText(status), AdminRole::getStatus, status)
                        .orderByDesc(AdminRole::getIsSystem)
                        .orderByAsc(AdminRole::getId));
        return PageResult.of(p.getRecords().stream().map(AdminRoleVO::of).toList(), p.getTotal(), page, size);
    }

    @Override
    public List<AdminRoleVO> options(String operatorRoleKey) {
        boolean callerSuper = AdminConstants.SUPER_ADMIN_ROLE_KEY.equals(operatorRoleKey);
        return roleMapper.selectList(Wrappers.<AdminRole>lambdaQuery()
                        .eq(AdminRole::getStatus, "active")
                        .orderByAsc(AdminRole::getId))
                .stream()
                // 非超级管理员调用下拉时，隐藏超级管理员角色，杜绝越权指派入口
                .filter(r -> callerSuper || !AdminConstants.SUPER_ADMIN_ROLE_KEY.equals(r.getRoleKey()))
                .map(AdminRoleVO::of)
                .toList();
    }

    @Override
    public AdminRoleVO detail(Long id) {
        return AdminRoleVO.of(requireEntity(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminRoleVO create(AdminRoleCreateRequest request) {
        AdminPermissionCatalog.validate(request.getPermissions(), false);
        Long dup = roleMapper.selectCount(Wrappers.<AdminRole>lambdaQuery()
                .eq(AdminRole::getRoleKey, request.getRoleKey()));
        if (dup != null && dup > 0) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "角色标识已存在");
        }
        long now = Instant.now().toEpochMilli();
        AdminRole role = new AdminRole();
        role.setRoleKey(request.getRoleKey());
        role.setRoleName(request.getRoleName());
        role.setDescription(request.getDescription() == null ? "" : request.getDescription());
        role.setPermissions(PermissionCodec.encode(request.getPermissions()));
        role.setIsSystem(Boolean.FALSE);
        role.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : "active");
        role.setCreatedAt(now);
        role.setUpdatedAt(now);
        roleMapper.insert(role);
        return AdminRoleVO.of(role);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminRoleVO update(Long id, AdminRoleUpdateRequest request) {
        AdminRole role = requireEntity(id);
        if (StringUtils.hasText(request.getRoleName())) {
            role.setRoleName(request.getRoleName());
        }
        if (request.getDescription() != null) {
            role.setDescription(request.getDescription());
        }
        if (request.getPermissions() != null) {
            AdminPermissionCatalog.validate(request.getPermissions(),
                    AdminConstants.SUPER_ADMIN_ROLE_KEY.equals(role.getRoleKey()));
            List<String> perms = new ArrayList<>(request.getPermissions());
            // 超级管理员角色必须恒含 "*"，防止被改掉全部权限导致锁死自身
            if (AdminConstants.SUPER_ADMIN_ROLE_KEY.equals(role.getRoleKey()) && !perms.contains("*")) {
                perms.add("*");
            }
            role.setPermissions(PermissionCodec.encode(perms));
        }
        if (StringUtils.hasText(request.getStatus())) {
            if (Boolean.TRUE.equals(role.getIsSystem()) && !"active".equals(request.getStatus())) {
                throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "内置角色不可禁用");
            }
            // 超级管理员角色不可被禁用（即使非内置角色，也强制保持启用）
            if (AdminConstants.SUPER_ADMIN_ROLE_KEY.equals(role.getRoleKey()) && !"active".equals(request.getStatus())) {
                throw BizException.of(ResultCode.AUTH_FORBIDDEN, "超级管理员角色不可禁用");
            }
            role.setStatus(request.getStatus());
        }
        role.setUpdatedAt(Instant.now().toEpochMilli());
        roleMapper.updateById(role);
        return AdminRoleVO.of(role);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id) {
        AdminRole role = requireEntity(id);
        if (Boolean.TRUE.equals(role.getIsSystem())) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "内置角色不可删除");
        }
        Long inUse = adminUserMapper.selectCount(Wrappers.<AdminUser>lambdaQuery()
                .eq(AdminUser::getRoleId, id)
                .isNull(AdminUser::getDeletedAt));
        if (inUse != null && inUse > 0) {
            throw BizException.of(ResultCode.COMMON_PARAM_INVALID, "仍有管理员使用该角色，无法删除");
        }
        long now = Instant.now().toEpochMilli();
        role.setDeletedAt(now);
        role.setUpdatedAt(now);
        roleMapper.updateById(role);
    }

    @Override
    public AdminRole requireEntity(Long id) {
        AdminRole role = id == null ? null : roleMapper.selectById(id);
        if (role == null || role.getDeletedAt() != null) {
            throw BizException.of(ResultCode.COMMON_NOT_FOUND, "角色不存在");
        }
        return role;
    }
}
