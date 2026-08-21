package yunyu.jxforum.core.school.entity;

import java.math.BigDecimal;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 校区表（数据库设计文档 4.4）。唯一约束：同校下校区名唯一。
 * <p>经纬度为 gcj02 坐标，跑腿距离计算与地图展示用。
 */
@Data
@TableName("yunyu_compus_core_campus")
public class Campus {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long schoolId;

    private String name;

    private String location;

    private BigDecimal latitude;

    private BigDecimal longitude;

    /** 跑腿客服二维码。 */
    private String runnerServiceQr;

    private Integer sort;

    private Integer enabled;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
