package yunyu.jxforum.digital.admin.service;

import java.util.List;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.admin.dto.AdminRoleCreateRequest;
import yunyu.jxforum.digital.admin.dto.AdminRoleUpdateRequest;
import yunyu.jxforum.digital.admin.entity.AdminRole;
import yunyu.jxforum.digital.admin.vo.AdminRoleVO;

/**
 * 角色权限管理。
 */
public interface AdminRoleService {

    PageResult<AdminRoleVO> page(int page, int size, String status);

    /** 下拉选项：全部启用角色（非超级管理员调用时不返回超级管理员角色）。 */
    List<AdminRoleVO> options(String operatorRoleKey);

    AdminRoleVO detail(Long id);

    AdminRoleVO create(AdminRoleCreateRequest request);

    AdminRoleVO update(Long id, AdminRoleUpdateRequest request);

    /** 删除角色（内置角色 / 仍有管理员在用时拒绝）。 */
    void remove(Long id);

    /** 内部取实体，供登录组装 claim 使用。 */
    AdminRole requireEntity(Long id);
}
