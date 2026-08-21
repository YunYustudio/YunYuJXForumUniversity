package yunyu.jxforum.core.report.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 举报（数据库设计文档 4.20）。
 * <p>零外键约定：{@code target_id} 指向帖子或评论，由应用层校验存在性。
 */
@Data
@TableName("yunyu_compus_core_report")
public class Report {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long reporterId;

    /** post / comment。 */
    private String targetType;

    private Long targetId;

    /** spam / porn / illegal / abuse / other。 */
    private String reason;

    private String description;

    /** pending / processing / resolved / rejected。 */
    private String status;

    private Long handledBy;

    private Long handledAt;

    private String handleNote;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
