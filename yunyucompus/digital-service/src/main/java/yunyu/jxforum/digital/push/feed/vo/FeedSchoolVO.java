package yunyu.jxforum.digital.push.feed.vo;

import java.util.List;

import lombok.Data;

/**
 * 学校节点（桌面推送助手绑定群用）。
 */
@Data
public class FeedSchoolVO {

    private Long schoolId;

    private String schoolName;

    private List<FeedCampusVO> campuses;
}
