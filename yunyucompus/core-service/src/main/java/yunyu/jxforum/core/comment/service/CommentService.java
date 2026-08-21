package yunyu.jxforum.core.comment.service;

import java.util.Collection;
import java.util.List;

import yunyu.jxforum.common.api.PageResult;
import yunyu.jxforum.core.comment.dto.AdminCommentQuery;
import yunyu.jxforum.core.comment.dto.CommentCreateRequest;
import yunyu.jxforum.core.comment.entity.Comment;
import yunyu.jxforum.core.comment.vo.AdminCommentVO;
import yunyu.jxforum.core.comment.vo.CommentVO;
import yunyu.jxforum.core.comment.vo.MyCommentVO;
import yunyu.jxforum.core.support.api.PageQuery;

/**
 * 评论服务（设计文档 3.2）。
 */
public interface CommentService {

    /** 发评论 / 楼中楼回复；走内容安全，违规抛 {@code BIZ_COMMENT_BLOCKED}。 */
    CommentVO create(Long userId, Long postId, CommentCreateRequest request);

    /** 帖子评论列表：只返回一级评论，每条带前若干条楼中楼预览与总回复数。 */
    PageResult<CommentVO> listByPost(Long userId, Long postId, PageQuery query);

    /** 某条一级评论下的全部楼中楼，分页。 */
    PageResult<CommentVO> replies(Long userId, Long rootId, PageQuery query);

    /** 我发表的评论列表（个人中心「评论」Tab），带所属帖子标题。 */
    PageResult<MyCommentVO> myComments(Long userId, PageQuery query);

    /** 作者删除自己的评论；一级评论会连带删除其下楼中楼。 */
    void deleteByAuthor(Long userId, Long commentId);

    /** 评论点赞 / 取消点赞，幂等；返回操作后的点赞状态。 */
    boolean toggleLike(Long userId, Long commentId, boolean like);

    /** 校验评论存在且可见，返回实体（供举报模块复用）。 */
    Comment requireVisibleComment(Long commentId);

    /** 按 ID 批量取评论，<b>含已删除</b>的（举报后台要看被删内容摘要）。 */
    List<Comment> listByIds(Collection<Long> commentIds);

    /* ---------- 管理后台 ---------- */

    PageResult<AdminCommentVO> adminPage(AdminCommentQuery query);

    /** 后台删除评论：记录处理人与原因后软删（设计文档 3.2「作者或管理员」）。 */
    void adminDelete(Long adminId, Long commentId, String reason);
}
