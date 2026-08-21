package yunyu.jxforum.core.post.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.core.post.entity.PostLike;

/**
 * 帖子点赞 Mapper。
 */
@Mapper
public interface PostLikeMapper extends BaseMapper<PostLike> {
}
