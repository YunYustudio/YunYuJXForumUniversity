package yunyu.jxforum.digital.admin.service;

import yunyu.jxforum.digital.admin.dto.AdminLoginRequest;
import yunyu.jxforum.digital.admin.dto.AdminPasswordChangeRequest;
import yunyu.jxforum.digital.admin.vo.AdminLoginVO;

/**
 * 管理后台登录态。
 */
public interface AdminAuthService {

    /** 账号密码登录，签发短时效 JWT（claim 携带 role）。 */
    AdminLoginVO login(AdminLoginRequest request, String clientIp);

    /** 当前登录管理员的身份与权限（前端刷新页面时拉取）。 */
    AdminLoginVO profile(Long adminId);

    /** 自助修改密码。 */
    void changePassword(Long adminId, AdminPasswordChangeRequest request);
}
