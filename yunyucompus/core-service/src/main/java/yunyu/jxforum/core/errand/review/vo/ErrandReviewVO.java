package yunyu.jxforum.core.errand.review.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.errand.review.entity.ErrandReview;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 跑腿评价视图。publisher / runner 为批量回填的用户摘要。
 */
@Data
@Schema(description = "跑腿评价")
public class ErrandReviewVO {

    @Schema(description = "评价ID")
    private Long id;

    @Schema(description = "订单ID")
    private Long orderId;

    @Schema(description = "评价人(发单人)ID")
    private Long publisherId;

    @Schema(description = "发单人摘要")
    private UserBriefVO publisher;

    @Schema(description = "被评价跑腿员ID")
    private Long runnerId;

    @Schema(description = "跑腿员摘要")
    private UserBriefVO runner;

    @Schema(description = "综合评分")
    private Integer overallRating;

    @Schema(description = "速度评分")
    private Integer speedRating;

    @Schema(description = "态度评分")
    private Integer attitudeRating;

    @Schema(description = "物品完好评分")
    private Integer integrityRating;

    @Schema(description = "评价内容")
    private String content;

    @Schema(description = "评价图片(JSON)")
    private String images;

    @Schema(description = "是否匿名")
    private Boolean anonymous;

    @Schema(description = "跑腿员回复")
    private String runnerReply;

    @Schema(description = "回复时间")
    private Long runnerRepliedAt;

    @Schema(description = "内容安全状态")
    private String auditStatus;

    @Schema(description = "创建时间")
    private Long createdAt;

    @Schema(description = "更新时间")
    private Long updatedAt;

    public static ErrandReviewVO of(ErrandReview r) {
        ErrandReviewVO vo = new ErrandReviewVO();
        vo.setId(r.getId());
        vo.setOrderId(r.getOrderId());
        vo.setPublisherId(r.getPublisherId());
        vo.setRunnerId(r.getRunnerId());
        vo.setOverallRating(r.getOverallRating());
        vo.setSpeedRating(r.getSpeedRating());
        vo.setAttitudeRating(r.getAttitudeRating());
        vo.setIntegrityRating(r.getIntegrityRating());
        vo.setContent(r.getContent());
        vo.setImages(r.getImages());
        vo.setAnonymous(r.getAnonymous());
        vo.setRunnerReply(r.getRunnerReply());
        vo.setRunnerRepliedAt(r.getRunnerRepliedAt());
        vo.setAuditStatus(r.getAuditStatus());
        vo.setCreatedAt(r.getCreatedAt());
        vo.setUpdatedAt(r.getUpdatedAt());
        return vo;
    }
}
