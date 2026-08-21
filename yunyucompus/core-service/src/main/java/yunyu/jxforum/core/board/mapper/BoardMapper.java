package yunyu.jxforum.core.board.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.core.board.entity.Board;

/**
 * 板块 Mapper。
 */
@Mapper
public interface BoardMapper extends BaseMapper<Board> {
}
