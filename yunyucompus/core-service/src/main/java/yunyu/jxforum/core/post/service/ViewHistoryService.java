package yunyu.jxforum.core.post.service;

import java.util.List;

import yunyu.jxforum.core.post.vo.ViewHistoryVO;

public interface ViewHistoryService {
    void recordAsync(long userId, long postId);

    List<ViewHistoryVO> recentByUser(long userId, int limit);
}
