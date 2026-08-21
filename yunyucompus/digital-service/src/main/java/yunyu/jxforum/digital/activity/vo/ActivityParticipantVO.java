package yunyu.jxforum.digital.activity.vo;

import lombok.Data;

import yunyu.jxforum.digital.activity.entity.ActivityParticipant;

/**
 * 活动参与视图。
 */
@Data
public class ActivityParticipantVO {

    private Long id;
    private Long activityId;
    private Long userId;
    private String status;
    private Long joinedAt;

    public static ActivityParticipantVO of(ActivityParticipant p) {
        if (p == null) {
            return null;
        }
        ActivityParticipantVO vo = new ActivityParticipantVO();
        vo.setId(p.getId());
        vo.setActivityId(p.getActivityId());
        vo.setUserId(p.getUserId());
        vo.setStatus(p.getStatus());
        vo.setJoinedAt(p.getJoinedAt());
        return vo;
    }
}
