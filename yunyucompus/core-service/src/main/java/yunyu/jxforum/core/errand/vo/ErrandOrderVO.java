package yunyu.jxforum.core.errand.vo;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import yunyu.jxforum.core.errand.entity.ErrandOrder;
import yunyu.jxforum.core.errand.review.vo.ErrandReviewVO;
import yunyu.jxforum.core.user.vo.UserBriefVO;

/**
 * 跑腿订单视图。publisher / runner 为批量回填的用户摘要（防 N+1）。
 */
@Data
@Schema(description = "跑腿订单")
public class ErrandOrderVO {

    @Schema(description = "订单ID")
    private Long id;

    @Schema(description = "订单编号")
    private String orderNo;

    @Schema(description = "任务标题")
    private String title;

    @Schema(description = "跑腿类型：FETCH=代取 / SEND=代送 / HELP=代办")
    private String type;

    @Schema(description = "赏金(分)")
    private Integer priceFen;

    @Schema(description = "平台手续费(分)")
    private Integer commissionFen;

    @Schema(description = "实付(分)")
    private Integer totalPayFen;

    @Schema(description = "取件地点")
    private String pickup;

    @Schema(description = "送达地点")
    private String delivery;

    @Schema(description = "任务详情")
    private String detail;

    @Schema(description = "学校ID")
    private Long schoolId;

    @Schema(description = "校区ID")
    private Long campusId;

    @Schema(description = "发布人ID")
    private Long publisherId;

    @Schema(description = "发布人摘要")
    private UserBriefVO publisher;

    @Schema(description = "接单人ID")
    private Long runnerId;

    @Schema(description = "接单人摘要")
    private UserBriefVO runner;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "取消原因")
    private String cancelReason;

    @Schema(description = "创建时间")
    private Long createdAt;

    @Schema(description = "接单截止时间")
    private Long deadlineAt;

    @Schema(description = "支付时间")
    private Long paidAt;

    @Schema(description = "接单时间")
    private Long acceptedAt;

    @Schema(description = "送达时间")
    private Long deliveredAt;

    @Schema(description = "确认时间")
    private Long confirmedAt;

    @Schema(description = "完成凭证备注")
    private String finishRemark;

    @Schema(description = "完成凭证图片(JSON)")
    private String finishImages;

    @Schema(description = "评价评分")
    private Integer rating;

    @Schema(description = "评价内容")
    private String reviewContent;

    @Schema(description = "评价时间")
    private Long reviewedAt;

    @Schema(description = "当前用户是否为发布人")
    private Boolean owner = false;

    @Schema(description = "当前用户是否为接单人")
    private Boolean runnerOwner = false;

    @Schema(description = "内嵌评价（订单完成后存在）")
    private ErrandReviewVO review;

    public static ErrandOrderVO of(ErrandOrder o) {
        ErrandOrderVO vo = new ErrandOrderVO();
        vo.setId(o.getId());
        vo.setOrderNo(o.getOrderNo());
        vo.setTitle(o.getTitle());
        vo.setType(o.getType());
        vo.setPriceFen(o.getPriceFen());
        vo.setCommissionFen(o.getCommissionFen());
        vo.setTotalPayFen(o.getTotalPayFen());
        vo.setPickup(o.getPickup());
        vo.setDelivery(o.getDelivery());
        vo.setDetail(o.getDetail());
        vo.setSchoolId(o.getSchoolId());
        vo.setCampusId(o.getCampusId());
        vo.setPublisherId(o.getPublisherId());
        vo.setRunnerId(o.getRunnerId());
        vo.setStatus(o.getStatus());
        vo.setCancelReason(o.getCancelReason());
        vo.setCreatedAt(o.getCreatedAt());
        vo.setDeadlineAt(o.getDeadlineAt());
        vo.setPaidAt(o.getPaidAt());
        vo.setAcceptedAt(o.getAcceptedAt());
        vo.setDeliveredAt(o.getDeliveredAt());
        vo.setConfirmedAt(o.getConfirmedAt());
        vo.setFinishRemark(o.getFinishRemark());
        vo.setFinishImages(o.getFinishImages());
        vo.setRating(o.getRating());
        vo.setReviewContent(o.getReviewContent());
        vo.setReviewedAt(o.getReviewedAt());
        return vo;
    }

    public void fillOwnership(Long userId) {
        this.owner = userId != null && userId.equals(this.publisherId);
        this.runnerOwner = userId != null && userId.equals(this.runnerId);
    }

    /** 批量回填发布人/接单人摘要。 */
    public static void fillBriefs(List<ErrandOrderVO> list,
                                  java.util.Map<Long, UserBriefVO> publisherMap,
                                  java.util.Map<Long, UserBriefVO> runnerMap) {
        for (ErrandOrderVO vo : list) {
            if (vo.getPublisherId() != null) {
                vo.setPublisher(publisherMap.get(vo.getPublisherId()));
            }
            if (vo.getRunnerId() != null) {
                vo.setRunner(runnerMap.get(vo.getRunnerId()));
            }
        }
    }
}
