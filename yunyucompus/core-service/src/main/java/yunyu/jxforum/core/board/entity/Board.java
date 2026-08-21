package yunyu.jxforum.core.board.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 板块（数据库设计文档 4.14）。唯一约束：board_key。
 */
@Data
@TableName("yunyu_compus_core_board")
public class Board {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String description;

    /** 板块标识 key，前端路由与埋点使用。 */
    private String boardKey;

    private String icon;

    private String color;

    private String cover;

    private Integer sort;

    private Integer enabled;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
