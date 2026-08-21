// 评论模块（api/comment.js）
// 写/读列表走 /wechatapi/post/{id}/comment(s)；单条操作走 /wechatapi/comment/{id}/**
import { post, get, del } from '@/utils/request'

// 发评论（CommentCreateRequest → CommentVO），parentId 为楼中楼时必填
export function createComment(postId, content, parentId) {
  const body = { content }
  if (parentId != null) body.parentId = parentId
  return post('/wechatapi/post/' + postId + '/comment', body)
}

// 帖子评论列表（游客可访问，PageResult<CommentVO>；登录后返回点赞状态与删除权限位）
export function fetchComments(postId, page = 1, size = 20) {
  return get('/wechatapi/post/' + postId + '/comments', { page, size }, { auth: 'optional', silent: true })
}

// 楼中楼回复列表（游客可访问，PageResult<CommentVO>；登录后返回点赞状态与删除权限位）
export function fetchReplies(rootId, page = 1, size = 20) {
  return get('/wechatapi/comment/' + rootId + '/replies', { page, size }, { auth: 'optional', silent: true })
}

// 我的评论列表（PageResult<MyCommentVO>，带所属帖子标题，个人中心「评论」Tab）
export function fetchMyComments(page = 1, size = 20) {
  return get('/wechatapi/comment/mine', { page, size })
}

// 删除评论（Void）
export function deleteComment(commentId) {
  return del('/wechatapi/comment/' + commentId)
}

// 点赞 / 取消点赞评论（Boolean）
export function likeComment(commentId) {
  return post('/wechatapi/comment/' + commentId + '/like')
}
export function unlikeComment(commentId) {
  return del('/wechatapi/comment/' + commentId + '/like')
}
