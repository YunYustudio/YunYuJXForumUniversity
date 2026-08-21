package yunyu.jxforum.digital.guide.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Getter;
import lombok.Setter;

/**
 * 校园指南内容（按学校+校区+模块配置）。
 * <p>{@code images} 为 JSON 文本（详情图片列表），以 String 透传前端解析。
 */
@Getter
@Setter
@TableName("yunyu_compus_digital_campus_guide")
public class CampusGuide {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long schoolId;
    private Long campusId;
    /** 模块：scenery / report / calendar / teaching / dorm / canteen。 */
    private String moduleKey;
    private String title;
    private String summary;
    private String content;
    private String coverUrl;
    private String images;
    private String source;
    private Long checkedAt;
    /** 状态：draft / published / disabled。 */
    private String status;
    private Integer sort;
    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;
    private Long deletedAt;
}
