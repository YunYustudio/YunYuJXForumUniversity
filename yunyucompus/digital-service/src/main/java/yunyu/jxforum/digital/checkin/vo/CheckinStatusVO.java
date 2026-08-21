package yunyu.jxforum.digital.checkin.vo;

import java.util.List;

import lombok.Data;

/**
 * 签到状态（本月日历 + 连续天数）。
 */
@Data
public class CheckinStatusVO {

    /** 当前连续天数（断签为 0）。 */
    private Integer streakDays;

    /** 本月签到次数。 */
    private Integer monthTotal;

    /** 本月已签到日期（yyyy-MM-dd）。 */
    private List<String> checkedDates;
}
