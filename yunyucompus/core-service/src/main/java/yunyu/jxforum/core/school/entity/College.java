package yunyu.jxforum.core.school.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 院系表（数据库设计文档 4.5）。唯一约束：同校下院系名唯一。
 */
@Data
@TableName("yunyu_compus_core_college")
public class College {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long schoolId;

    private String name;

    private Integer sort;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
