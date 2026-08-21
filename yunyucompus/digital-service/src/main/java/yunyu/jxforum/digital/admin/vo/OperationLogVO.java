package yunyu.jxforum.digital.admin.vo;

import lombok.Data;
import yunyu.jxforum.digital.admin.entity.SystemOperationLog;

/**
 * 操作日志出参。
 */
@Data
public class OperationLogVO {

    private Long id;
    private String module;
    private String action;
    private String description;
    private String targetId;
    private String requestMethod;
    private String requestPath;
    private String requestParams;
    private Integer responseCode;
    private Long operatorId;
    private String operatorName;
    private String clientIp;
    private Long duration;
    private Long createdAt;

    public static OperationLogVO of(SystemOperationLog log) {
        if (log == null) {
            return null;
        }
        OperationLogVO vo = new OperationLogVO();
        vo.setId(log.getId());
        vo.setModule(log.getModule());
        vo.setAction(log.getAction());
        vo.setDescription(log.getDescription());
        vo.setTargetId(log.getTargetId());
        vo.setRequestMethod(log.getRequestMethod());
        vo.setRequestPath(log.getRequestPath());
        vo.setRequestParams(log.getRequestParams());
        vo.setResponseCode(log.getResponseCode());
        vo.setOperatorId(log.getOperatorId());
        vo.setOperatorName(log.getOperatorName());
        vo.setClientIp(log.getClientIp());
        vo.setDuration(log.getDuration());
        vo.setCreatedAt(log.getCreatedAt());
        return vo;
    }
}
