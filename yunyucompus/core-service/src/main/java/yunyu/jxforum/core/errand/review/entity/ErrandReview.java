package yunyu.jxforum.core.errand.review.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

/**
 * 跑腿评价（数据库设计文档 4.17）。每订单一条（uk_order_id），多维评分 + 内容安全审核。
 */
@Data
@TableName("yunyu_compus_core_errand_review")
public class ErrandReview {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long publisherId;

    private Long runnerId;

    private Integer overallRating;

    private Integer speedRating;

    private Integer attitudeRating;

    private Integer integrityRating;

    private String content;

    private String images;

    private Boolean anonymous;

    private String runnerReply;

    private Long runnerRepliedAt;

    private String auditStatus;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
