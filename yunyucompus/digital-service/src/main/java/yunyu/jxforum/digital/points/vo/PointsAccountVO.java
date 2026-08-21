package yunyu.jxforum.digital.points.vo;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import lombok.Data;

/**
 * 积分账户视图（用户端）。
 */
@Data
public class PointsAccountVO {

    private Long userId;
    private Integer totalEarned;
    private Integer totalSpent;
    private Integer balance;
    private Integer frozen;

    public static PointsAccountVO of(yunyu.jxforum.digital.points.entity.PointsAccount a) {
        if (a == null) {
            return null;
        }
        PointsAccountVO vo = new PointsAccountVO();
        vo.setUserId(a.getUserId());
        vo.setTotalEarned(a.getTotalEarned());
        vo.setTotalSpent(a.getTotalSpent());
        vo.setBalance(a.getBalance());
        vo.setFrozen(a.getFrozen());
        return vo;
    }
}
