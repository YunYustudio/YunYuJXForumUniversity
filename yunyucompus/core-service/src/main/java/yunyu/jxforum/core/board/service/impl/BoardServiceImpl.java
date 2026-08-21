package yunyu.jxforum.core.board.service.impl;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;

import lombok.RequiredArgsConstructor;
import yunyu.jxforum.common.enums.ResultCode;
import yunyu.jxforum.common.exception.BizException;
import yunyu.jxforum.core.board.dto.BoardSaveRequest;
import yunyu.jxforum.core.board.entity.Board;
import yunyu.jxforum.core.board.mapper.BoardMapper;
import yunyu.jxforum.core.board.service.BoardService;
import yunyu.jxforum.core.board.vo.BoardVO;

/**
 * 板块服务实现。板块数量极少（十几个量级），直接查库不加缓存，避免缓存一致性成本。
 */
@Service
@RequiredArgsConstructor
public class BoardServiceImpl implements BoardService {

    private static final int ENABLED = 1;

    private final BoardMapper boardMapper;

    @Override
    public List<BoardVO> listEnabled() {
        return boardMapper.selectList(Wrappers.<Board>lambdaQuery()
                        .eq(Board::getEnabled, ENABLED)
                        .orderByAsc(Board::getSort)
                        .orderByAsc(Board::getId))
                .stream().map(BoardVO::of).toList();
    }

    @Override
    public List<BoardVO> listAll() {
        return boardMapper.selectList(Wrappers.<Board>lambdaQuery()
                        .orderByAsc(Board::getSort)
                        .orderByAsc(Board::getId))
                .stream().map(BoardVO::of).toList();
    }

    @Override
    public void checkPostable(Long boardId) {
        if (boardId == null) {
            return;
        }
        Board board = boardMapper.selectById(boardId);
        if (board == null || !Objects.equals(ENABLED, board.getEnabled())) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "板块不存在或已停用");
        }
    }

    @Override
    public String titleOf(Long boardId) {
        if (boardId == null) {
            return null;
        }
        Board board = boardMapper.selectById(boardId);
        return board == null ? null : board.getTitle();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long create(BoardSaveRequest request) {
        ensureKeyFree(request.getBoardKey(), null);
        Board board = new Board();
        apply(board, request);
        board.setEnabled(request.getEnabled() == null ? ENABLED : request.getEnabled());
        boardMapper.insert(board);
        return board.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long id, BoardSaveRequest request) {
        if (boardMapper.selectById(id) == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "板块不存在");
        }
        ensureKeyFree(request.getBoardKey(), id);
        Board board = new Board();
        board.setId(id);
        apply(board, request);
        if (request.getEnabled() != null) {
            board.setEnabled(request.getEnabled());
        }
        boardMapper.updateById(board);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        if (boardMapper.selectById(id) == null) {
            throw new BizException(ResultCode.COMMON_NOT_FOUND, "板块不存在");
        }
        // 软删除：历史帖子的 board_id 保留，前端按 board 查不到时回落为「未分类」
        boardMapper.deleteById(id);
    }

    private void ensureKeyFree(String boardKey, Long excludeId) {
        long count = boardMapper.selectCount(Wrappers.<Board>lambdaQuery()
                .eq(Board::getBoardKey, boardKey.trim())
                .ne(excludeId != null, Board::getId, excludeId));
        if (count > 0) {
            throw new BizException(ResultCode.COMMON_PARAM_INVALID, "板块标识已存在");
        }
    }

    private void apply(Board board, BoardSaveRequest request) {
        board.setTitle(request.getTitle().trim());
        board.setDescription(request.getDescription());
        board.setBoardKey(request.getBoardKey().trim());
        board.setIcon(request.getIcon());
        board.setColor(request.getColor());
        board.setCover(request.getCover());
        if (request.getSort() != null) {
            board.setSort(request.getSort());
        }
    }
}
