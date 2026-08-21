package yunyu.jxforum.digital.push.feed.vo;

import java.util.List;

import lombok.Data;

/**
 * {@code GET /schools/list} 响应。
 */
@Data
public class FeedSchoolListVO {

    private List<FeedSchoolVO> schools;

    public FeedSchoolListVO(List<FeedSchoolVO> schools) {
        this.schools = schools;
    }
}
