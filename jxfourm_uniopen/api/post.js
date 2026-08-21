// 帖子模块（api/post.js）
// 网关路径前缀 /wechatapi/post → 后端 /api/post
import { post, get, put, del } from '@/utils/request'

// 发帖（PostCreateRequest → PostPublishVO: postId/status/auditStatus/message）
export function createPost(payload) {
  return post('/wechatapi/post', payload)
}

// 热榜（游客可访问，List<PostVO>；登录态下回填 liked/favorited，故有 token 就带上）
export function fetchTrending(campusId, limit = 20) {
  const params = { limit }
  if (campusId != null) params.campusId = campusId
  return get('/wechatapi/post/trending', params, { auth: 'optional', silent: true })
}

export function searchPosts(keyword, page = 1, size = 20) {
  return get('/wechatapi/post/search', { keyword, page, size }, { auth: 'optional' })
}

// 我发布的（PageResult<PostVO>）
export function fetchMyPosts(page = 1, size = 20) {
  return get('/wechatapi/post/mine', { page, size })
}

// 我收藏的（PageResult<PostVO>）
export function fetchFavorites(page = 1, size = 20) {
  return get('/wechatapi/post/favorites', { page, size })
}

// 我点赞过的（PageResult<PostVO>，按点赞时间倒序，个人中心「点赞」Tab）
export function fetchMyLiked(page = 1, size = 20) {
  return get('/wechatapi/post/liked', { page, size })
}

// 我发布的帖子获赞总数（Long，个人中心统计格）
export function fetchEarnedLikes() {
  return get('/wechatapi/post/earned-likes', null, { silent: true })
}

// 最近 24 小时浏览记录（List<ViewHistoryVO>）
export function fetchViewHistory(limit = 50) {
  return get('/wechatapi/post/view-history', { limit }, { silent: true })
}

// 帖子详情（游客可访问，PostDetailVO；登录后额外返回点赞/收藏状态，故有 token 就带上）
export function fetchPostDetail(postId) {
  return get('/wechatapi/post/' + postId, null, { auth: 'optional', silent: true })
}

// 点赞 / 取消点赞（Boolean）
export function likePost(postId) {
  return post('/wechatapi/post/' + postId + '/like')
}
export function unlikePost(postId) {
  return del('/wechatapi/post/' + postId + '/like')
}

// 收藏 / 取消收藏（Boolean）
export function favoritePost(postId) {
  return post('/wechatapi/post/' + postId + '/favorite')
}
export function unfavoritePost(postId) {
  return del('/wechatapi/post/' + postId + '/favorite')
}

// 删除帖子（Void）
export function deletePost(postId) {
  return del('/wechatapi/post/' + postId)
}
