package yunyu.jxforum.core.social.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.core.social.entity.UserBlock;

/**
 * 拉黑关系 Mapper。
 */
@Mapper
public interface UserBlockMapper extends BaseMapper<UserBlock> {
}
