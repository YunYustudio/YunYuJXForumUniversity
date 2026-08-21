package yunyu.jxforum.digital.push.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.digital.push.entity.UserSubscribeLog;

/**
 * 订阅消息流水 Mapper。
 */
@Mapper
public interface UserSubscribeLogMapper extends BaseMapper<UserSubscribeLog> {
}
