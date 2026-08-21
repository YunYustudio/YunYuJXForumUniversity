package yunyu.jxforum.core.post.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.core.post.entity.PostFavorite;

/**
 * 帖子收藏 Mapper。
 */
@Mapper
public interface PostFavoriteMapper extends BaseMapper<PostFavorite> {
}
