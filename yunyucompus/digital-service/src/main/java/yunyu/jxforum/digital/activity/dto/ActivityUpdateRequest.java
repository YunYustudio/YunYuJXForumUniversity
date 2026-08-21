package yunyu.jxforum.digital.activity.dto;

import lombok.Data;

/**
 * 活动更新请求（管理后台，全字段可选）。
 */
@Data
public class ActivityUpdateRequest {

    private String title;
    private String subtitle;
    private String coverUrl;
    private String content;
    private String activityType;
    private Long startTime;
    private Long endTime;
    private String location;
    private Integer maxParticipants;
    private String status;
    private Integer rewardPoints;
    private Long schoolId;
    private Integer sort;
    private Integer enabled;
}
