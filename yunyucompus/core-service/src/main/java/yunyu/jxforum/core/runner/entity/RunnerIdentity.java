package yunyu.jxforum.core.runner.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 跑腿员实名绑定表（数据库设计文档 4.19）。
 * <p>身份证 HMAC-SHA256 不可逆存储，一人一行，防一证多号（合规）。
 * <p>原始身份证号<b>绝不落库</b>，仅存 HMAC 摘要 + 后4位（脱敏展示用）。
 */
@Data
@TableName("yunyu_compus_core_runner_identity")
public class RunnerIdentity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 用户ID（一人一行）。 */
    private Long userId;

    /** 身份证 HMAC-SHA256 摘要（不可逆，用于唯一约束防一证多号）。 */
    private String idCardHmac;

    /** 身份证后4位（脱敏展示）。 */
    private String idCardLast4;

    /** 已核验姓名。 */
    private String verifiedName;

    /** 核验服务商：tencent_cloud / alibaba_cloud / mock。 */
    private String provider;

    /** 状态：active / revoked。 */
    private String status;

    /** 同意协议版本。 */
    private String consentVersion;

    /** 同意时间。 */
    private Long consentedAt;

    /** 核验时间。 */
    private Long verifiedAt;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
