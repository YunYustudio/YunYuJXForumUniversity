package yunyu.jxforum.digital.admin.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.digital.admin.entity.AdminUser;

/**
 * 管理员账号 Mapper。
 */
@Mapper
public interface AdminUserMapper extends BaseMapper<AdminUser> {

    /**
     * 登录专用：显式取出 {@code password_hash}（实体上默认 {@code select=false} 不返回）。
     */
    @Select("SELECT id, username, password_hash, display_name, role_id, status, must_change_password, last_login_at, "
            + "created_at, updated_at, deleted_at "
            + "FROM yunyu_compus_digital_admin_user WHERE username = #{username} AND deleted_at IS NULL LIMIT 1")
    AdminUser selectForLogin(@Param("username") String username);
}
