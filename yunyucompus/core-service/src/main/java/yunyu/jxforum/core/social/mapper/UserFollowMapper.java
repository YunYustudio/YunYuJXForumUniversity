package yunyu.jxforum.core.social.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.core.social.entity.UserFollow;

/**
 * 关注关系 Mapper。只用 BaseMapper + LambdaQueryWrapper，禁止手写 SQL 拼接。
 */
@Mapper
public interface UserFollowMapper extends BaseMapper<UserFollow> {
}
