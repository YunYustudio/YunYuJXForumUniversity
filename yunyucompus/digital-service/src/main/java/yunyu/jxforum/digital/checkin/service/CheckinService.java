package yunyu.jxforum.digital.checkin.service;

import yunyu.jxforum.digital.checkin.vo.CheckinStatusVO;
import yunyu.jxforum.digital.checkin.vo.UserCheckinVO;

/**
 * 签到服务：每日签到 + 连续天数 + 签到奖励积分。
 */
public interface CheckinService {

    /** 今日签到（幂等：已签返回原有记录，不重复发奖）。 */
    UserCheckinVO checkin(Long userId);

    /** 签到状态（连续天数 + 本月日历）。 */
    CheckinStatusVO status(Long userId);
}
