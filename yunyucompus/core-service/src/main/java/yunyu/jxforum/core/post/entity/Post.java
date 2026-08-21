package yunyu.jxforum.core.post.entity;

import java.util.List;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;

import lombok.Data;

/**
 * 帖子（数据库设计文档 4.9，core 库核心表）。
 * <p>{@code images} 是 MySQL JSON 列，用 {@link JacksonTypeHandler} 映射成 {@code List<String>}，
 * 因此类上必须开 {@code autoResultMap = true}，否则查询结果不会走 typeHandler。
 * <p>计数字段 {@code like_count/comment_count/view_count} 为冗余列，写时用 SQL 原子自增维护，
 * 严禁「查出来 +1 再 update」，那是并发丢更新的经典写法。
 */
@Data
@TableName(value = "yunyu_compus_core_post", autoResultMap = true)
public class Post {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long boardId;

    private Long authorId;

    private Long schoolId;

    private Long campusId;

    private String title;

    private String content;

    /** 图片 URL 列表，落库为 JSON 数组。 */
    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> images;

    private String contactType;

    private String contactValue;

    private Integer likeCount;

    private Integer commentCount;

    private Integer viewCount;

    /** 自动热榜分数，由热度定时任务按互动量和发布时间衰减计算。 */
    private Double hotScore;

    /** 最近一次热度分数计算时间戳。 */
    private Long hotScoreAt;

    private Long lastCommentAt;

    /** published / pending / blocked / deleted。 */
    private String status;

    private Integer pinned;

    private Integer featured;

    private Integer trending;

    /** 运营热门标记时间戳，保留兼容，不参与自动热榜计算。 */
    private Long trendingAt;

    /** 内容安全状态：pass / pending / blocked / review。 */
    private String auditStatus;

    private String auditDetail;

    /** 企微推送标记，由 digital-service 消费事件后回写。 */
    private Integer wecomPushed;

    private Long wecomPushedAt;

    private Long moderatedBy;

    private String moderationReason;

    private Long moderatedAt;

    private String sourceSystem;

    @TableField(fill = FieldFill.INSERT)
    private Long createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updatedAt;

    private Long deletedAt;
}
