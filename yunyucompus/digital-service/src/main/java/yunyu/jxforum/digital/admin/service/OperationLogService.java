package yunyu.jxforum.digital.admin.service;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.admin.entity.SystemOperationLog;
import yunyu.jxforum.digital.admin.vo.OperationLogVO;

/**
 * 操作审计日志。
 */
public interface OperationLogService {

    /** AOP 写入，异常必须吞掉，不能影响主业务。 */
    void record(SystemOperationLog log);

    PageResult<OperationLogVO> page(int page, int size, String module, Long operatorId);
}
