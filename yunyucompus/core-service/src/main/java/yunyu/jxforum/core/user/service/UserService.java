package yunyu.jxforum.core.user.service;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.core.user.dto.AdminUserCreateRequest;
import yunyu.jxforum.core.user.dto.AdminUserQuery;
import yunyu.jxforum.core.user.dto.LoginRequest;
import yunyu.jxforum.core.user.dto.SwitchCampusRequest;
import yunyu.jxforum.core.user.dto.UpdateProfileRequest;
import yunyu.jxforum.core.user.entity.User;
import yunyu.jxforum.core.user.vo.AdminUserVO;
import yunyu.jxforum.core.user.vo.UserBriefVO;
import yunyu.jxforum.core.user.vo.UserLoginVO;
import yunyu.jxforum.core.user.vo.UserProfileVO;
import yunyu.jxforum.core.user.vo.SwitchCampusVO;

/**
 * 用户域服务。
 */
public interface UserService {

    /** 微信登录：code2session → 查/建用户 → 签发 JWT。 */
    UserLoginVO login(LoginRequest request);

    /** 「我的」：主表 + 资料表合并。 */
    UserProfileVO getMergedProfile(Long userId);

    /** 更新资料（只更新传入的非 null 字段）。 */
    UserProfileVO updateProfile(Long userId, UpdateProfileRequest request);

    /** 切换校区：首次免费，之后调 digital 扣积分。 */
    SwitchCampusVO switchCampus(Long userId, SwitchCampusRequest request);

    /** 校验用户存在且状态正常，返回实体（其他模块复用）。 */
    User requireActiveUser(Long userId);

    /** 批量取用户公开摘要，key=userId（帖子/评论作者回填用，避免 N+1）。 */
    Map<Long, UserBriefVO> briefMap(Collection<Long> userIds);

    /** 按昵称模糊匹配用户 ID 集合（后台跑腿员等模块按昵称检索复用）。 */
    Set<Long> userIdsByNickname(String keyword);

    /** 当前用户所在校区 ID，未设置返回 null。 */
    Long currentCampusId(Long userId);

    /** 当前用户归属的学校 + 校区；无资料行时返回 {@link UserLocation#EMPTY}。 */
    UserLocation locationOf(Long userId);

    /* ---------- 管理后台 ---------- */

    PageResult<AdminUserVO> adminPage(AdminUserQuery query);

    AdminUserVO adminDetail(Long userId);

    /** 后台新增论坛用户（手动建档，占位 openId，sourceSystem=admin）。 */
    AdminUserVO adminCreate(AdminUserCreateRequest request);

    /** 后台编辑论坛用户资料（只更新传入的非 null 字段，可编辑任意状态用户）。 */
    AdminUserVO adminUpdate(Long userId, UpdateProfileRequest request);

    /** 后台删除论坛用户（软删：用户主表 + 资料表，deleted_at 置位）。 */
    void adminRemove(Long userId, Long operatorId);

    void adminUpdateStatus(Long userId, String status, String reason);

    /** 后台变更用户角色：user 普通用户 / campus_admin 论坛管理员（授权或撤销）。 */
    void adminUpdateRole(Long operatorId, Long userId, String role, String reason);
}
