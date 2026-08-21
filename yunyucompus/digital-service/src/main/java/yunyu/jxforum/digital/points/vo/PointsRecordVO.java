package yunyu.jxforum.digital.points.vo;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import lombok.Data;

/**
 * 积分明细视图。
 */
@Data
public class PointsRecordVO {

    private Long id;
    private Long userId;
    private String type;
    private String source;
    private Integer amount;
    private Integer balanceAfter;
    private String description;
    private String refId;
    private Long createdAt;

    public static PointsRecordVO of(yunyu.jxforum.digital.points.entity.PointsRecord r) {
        if (r == null) {
            return null;
        }
        PointsRecordVO vo = new PointsRecordVO();
        vo.setId(r.getId());
        vo.setUserId(r.getUserId());
        vo.setType(r.getType());
        vo.setSource(r.getSource());
        vo.setAmount(r.getAmount());
        vo.setBalanceAfter(r.getBalanceAfter());
        vo.setDescription(r.getDescription());
        vo.setRefId(r.getRefId());
        vo.setCreatedAt(r.getCreatedAt());
        return vo;
    }
}
