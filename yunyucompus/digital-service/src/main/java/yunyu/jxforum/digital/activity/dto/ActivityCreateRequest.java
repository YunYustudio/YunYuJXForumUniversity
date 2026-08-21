package yunyu.jxforum.digital.activity.dto;

import jakarta.validation.constraints.NotBlank;

import lombok.Data;

/**
 * 活动创建请求（管理后台）。
 */
@Data
public class ActivityCreateRequest {

    @NotBlank
    private String title;

    private String subtitle;
    private String coverUrl;
    private String content;
    private String activityType = "normal";
    private Long startTime;
    private Long endTime;
    private String location;
    private Integer maxParticipants = 0;
    private String status = "draft";
    private Integer rewardPoints = 0;
    private Long schoolId;
    private Integer sort = 0;
    private Integer enabled = 1;
}
