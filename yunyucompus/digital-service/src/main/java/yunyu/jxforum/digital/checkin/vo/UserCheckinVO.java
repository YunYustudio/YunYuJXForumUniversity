package yunyu.jxforum.digital.checkin.vo;

import lombok.Data;

import yunyu.jxforum.digital.checkin.entity.UserCheckin;

/**
 * 签到记录视图。
 */
@Data
public class UserCheckinVO {

    private Long id;
    private Long userId;
    private String checkinDate;
    private Integer streakDays;
    private Long createdAt;

    public static UserCheckinVO of(UserCheckin c) {
        if (c == null) {
            return null;
        }
        UserCheckinVO vo = new UserCheckinVO();
        vo.setId(c.getId());
        vo.setUserId(c.getUserId());
        vo.setCheckinDate(c.getCheckinDate());
        vo.setStreakDays(c.getStreakDays());
        vo.setCreatedAt(c.getCreatedAt());
        return vo;
    }
}
