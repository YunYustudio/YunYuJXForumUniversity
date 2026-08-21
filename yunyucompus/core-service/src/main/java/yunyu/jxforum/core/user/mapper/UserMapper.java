package yunyu.jxforum.core.user.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.core.user.entity.User;

/**
 * 用户主表 Mapper。
 * <p>只继承 BaseMapper，复杂查询走 LambdaQueryWrapper，<b>禁止拼接 SQL 字符串</b>。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
