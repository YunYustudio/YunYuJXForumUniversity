package yunyu.jxforum.core.comment.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.core.comment.entity.CommentLike;

/**
 * 评论点赞 Mapper。
 */
@Mapper
public interface CommentLikeMapper extends BaseMapper<CommentLike> {
}
