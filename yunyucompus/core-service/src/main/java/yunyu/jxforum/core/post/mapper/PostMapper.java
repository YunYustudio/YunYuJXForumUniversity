package yunyu.jxforum.core.post.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import yunyu.jxforum.core.post.entity.Post;

/**
 * 帖子 Mapper。只用 BaseMapper + LambdaQueryWrapper，不写 XML（《ARCHITECTURE.md》分层铁律）。
 */
@Mapper
public interface PostMapper extends BaseMapper<Post> {
}
