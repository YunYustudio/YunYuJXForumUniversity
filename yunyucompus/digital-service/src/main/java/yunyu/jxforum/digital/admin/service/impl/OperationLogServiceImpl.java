package yunyu.jxforum.digital.admin.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.digital.admin.entity.SystemOperationLog;
import yunyu.jxforum.digital.admin.mapper.SystemOperationLogMapper;
import yunyu.jxforum.digital.admin.service.OperationLogService;
import yunyu.jxforum.digital.admin.vo.OperationLogVO;

/**
 * 操作日志服务实现（写入永不影响主业务）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OperationLogServiceImpl implements OperationLogService {

    private final SystemOperationLogMapper logMapper;

    @Override
    public void record(SystemOperationLog entity) {
        try {
            logMapper.insert(entity);
        } catch (Exception e) {
            log.warn("写操作日志失败 path={} err={}", entity.getRequestPath(), e.getMessage());
        }
    }

    @Override
    public PageResult<OperationLogVO> page(int page, int size, String module, Long operatorId) {
        Page<SystemOperationLog> p = logMapper.selectPage(Page.of(page, size),
                Wrappers.<SystemOperationLog>lambdaQuery()
                        .eq(StringUtils.hasText(module), SystemOperationLog::getModule, module)
                        .eq(operatorId != null, SystemOperationLog::getOperatorId, operatorId)
                        .orderByDesc(SystemOperationLog::getId));
        return PageResult.of(p.getRecords().stream().map(OperationLogVO::of).toList(),
                p.getTotal(), page, size);
    }
}
