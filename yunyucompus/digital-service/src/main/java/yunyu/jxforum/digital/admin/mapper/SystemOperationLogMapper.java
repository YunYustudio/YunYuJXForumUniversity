package yunyu.jxforum.digital.admin.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.digital.admin.entity.SystemOperationLog;

/**
 * 系统操作日志 Mapper（只追加）。
 */
@Mapper
public interface SystemOperationLogMapper extends BaseMapper<SystemOperationLog> {
}
