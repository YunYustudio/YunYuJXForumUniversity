package yunyu.jxforum.digital.push.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.digital.push.entity.WecomPushLog;

/**
 * 企微推送流水 Mapper。
 */
@Mapper
public interface WecomPushLogMapper extends BaseMapper<WecomPushLog> {
}
