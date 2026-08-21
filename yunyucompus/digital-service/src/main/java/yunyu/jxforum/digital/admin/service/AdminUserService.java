package yunyu.jxforum.digital.admin.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.admin.dto.AdminUserCreateRequest;
import yunyu.jxforum.digital.admin.dto.AdminUserUpdateRequest;
import yunyu.jxforum.digital.admin.vo.AdminUserVO;

/**
 * 管理员账号管理。
 */
public interface AdminUserService {

    PageResult<AdminUserVO> page(int page, int size, Long id, String keyword, String status);

    AdminUserVO detail(Long id);

    AdminUserVO create(AdminUserCreateRequest request, String operatorRoleKey);

    AdminUserVO update(Long id, AdminUserUpdateRequest request, String operatorRoleKey);

    /** 软删除管理员（禁止删除自己 / 超级管理员）。 */
    void remove(Long id, Long operatorId, String operatorRoleKey);
}
