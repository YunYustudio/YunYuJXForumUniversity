package yunyu.jxforum.core.user.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 用户主表（唯一用户源，数据库设计文档 4.1）。
 * <p>软删除字段 {@code deletedAt} 由全局配置 {@code logic-delete-field: deletedAt} 接管，
 * 审计字段由 {@code TimestampMetaObjectHandler} 自动填充，业务代码不要手动 set。
 * <p><b>严禁引入任何 credit_* / 信用分 / 等级字段（V2.8 已移除信用体系）。</b>
 */
@Data
@TableName("yunyu_compus_core_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 微信 OpenID，唯一索引 uk_open_id。 */
    private String openId;

    /** 微信 UnionID，多端兼容。 */
    private String unionId;

    private String nickname;

    private String avatar;

    /** 手机号，跑腿联系用；对外一律脱敏。 */
    private String phone;

    /** male / female。 */
    private String gender;

    /** user / campus_admin。 */
    private String role;

    /** active / disabled / banned。 */
    private String status;

    private Long lastLoginAt;

    private String sourceSystem;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
