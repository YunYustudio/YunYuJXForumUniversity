// 信息流模块（api/feed.js）
// 网关路径 /wechatapi/feed → 后端 /api/feed（游客可访问，但需带 schoolId/campusId 否则全站流）
import { get } from '@/utils/request'

// 首页信息流（PageResult<PostVO>）
// 游客可访问，但登录态下不传学校校区会取本人归属且返回 liked/favorited，故有 token 就带上。
export function fetchFeed(params) {
  const { schoolId, campusId, boardId, page = 1, size = 20 } = params || {}
  const query = { page, size }
  if (schoolId != null) query.schoolId = schoolId
  if (campusId != null) query.campusId = campusId
  if (boardId != null) query.boardId = boardId
  return get('/wechatapi/feed', query, { auth: 'optional', silent: true })
}
