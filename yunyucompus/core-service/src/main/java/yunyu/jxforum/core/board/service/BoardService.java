package yunyu.jxforum.core.board.service;

import java.util.List;

import yunyu.jxforum.core.board.dto.BoardSaveRequest;
import yunyu.jxforum.core.board.vo.BoardVO;

/**
 * 板块服务。
 */
public interface BoardService {

    /** 启用中的板块（小程序端）。 */
    List<BoardVO> listEnabled();

    /** 全部板块（后台，含停用）。 */
    List<BoardVO> listAll();

    /** 校验板块存在且启用，发帖时使用；boardId 为 null 表示不归属板块，直接放行。 */
    void checkPostable(Long boardId);

    /** 板块标题，板块不存在（含已删）时返回 null，由前端回落为「未分类」。 */
    String titleOf(Long boardId);

    Long create(BoardSaveRequest request);

    void update(Long id, BoardSaveRequest request);

    void delete(Long id);
}
