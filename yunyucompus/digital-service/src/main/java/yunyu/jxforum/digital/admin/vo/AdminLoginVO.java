package yunyu.jxforum.digital.admin.vo;

import java.util.List;

import lombok.Data;

/**
 * 登录出参：token + 身份 + 前端菜单渲染所需权限集合。
 */
@Data
public class AdminLoginVO {

    /** JWT，Authorization: Bearer {token}。 */
    private String token;

    /** 过期时间戳(ms)。 */
    private Long expireAt;

    private AdminUserVO admin;

    /** 角色标识（同 JWT role 声明）。 */
    private String roleKey;

    /** 权限菜单 key 集合。 */
    private List<String> permissions;

    /** 是否需要强制改密（种子管理员首启为 true）。 */
    private Boolean mustChangePassword;
}
