package yunyu.jxforum.digital.activity.vo;

import lombok.Data;

import yunyu.jxforum.digital.activity.entity.Activity;

/**
 * 活动视图。
 */
@Data
public class ActivityVO {

    private Long id;
    private String title;
    private String subtitle;
    private String coverUrl;
    private String content;
    private String activityType;
    private Long startTime;
    private Long endTime;
    private String location;
    private Integer maxParticipants;
    private Integer currentParticipants;
    private String status;
    private Integer rewardPoints;
    private Long schoolId;
    private Integer sort;
    private Integer enabled;

    public static ActivityVO of(Activity a) {
        if (a == null) {
            return null;
        }
        ActivityVO vo = new ActivityVO();
        vo.setId(a.getId());
        vo.setTitle(a.getTitle());
        vo.setSubtitle(a.getSubtitle());
        vo.setCoverUrl(a.getCoverUrl());
        vo.setContent(a.getContent());
        vo.setActivityType(a.getActivityType());
        vo.setStartTime(a.getStartTime());
        vo.setEndTime(a.getEndTime());
        vo.setLocation(a.getLocation());
        vo.setMaxParticipants(a.getMaxParticipants());
        vo.setCurrentParticipants(a.getCurrentParticipants());
        vo.setStatus(a.getStatus());
        vo.setRewardPoints(a.getRewardPoints());
        vo.setSchoolId(a.getSchoolId());
        vo.setSort(a.getSort());
        vo.setEnabled(a.getEnabled());
        return vo;
    }
}
