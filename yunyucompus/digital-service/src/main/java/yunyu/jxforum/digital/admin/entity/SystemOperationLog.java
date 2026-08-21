package yunyu.jxforum.digital.admin.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 系统操作日志（AOP 自动采集，只追加不修改、不软删）。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_system_operation_log")
public class SystemOperationLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 模块，如 coupon / activity / admin。 */
    private String module;

    /** 操作类型：create / update / delete / login / other。 */
    private String action;

    /** 操作描述。 */
    private String description;

    /** 目标业务 ID。 */
    private String targetId;

    /** 请求方法。 */
    private String requestMethod;

    /** 请求路径。 */
    private String requestPath;

    /** 请求参数（已脱敏的 JSON 文本）。 */
    private String requestParams;

    /** 响应状态：0 成功 / 1 失败。 */
    private Integer responseCode;

    /** 操作人 ID。 */
    private Long operatorId;

    /** 操作人名称。 */
    private String operatorName;

    /** 客户端 IP。 */
    private String clientIp;

    /** 耗时(ms)。 */
    private Long duration;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
}
