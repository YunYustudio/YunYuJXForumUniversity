// 活动模块（api/activity.js）
// 网关路径前缀 /wechatapi/activities → 后端 /api/activities（列表/详情游客可访问）
import { get, post } from '@/utils/request'

// 活动列表（PageResult<ActivityVO>）
export function fetchActivities(params) {
  const { schoolId, status, page = 1, size = 20 } = params || {}
  const query = { page, size }
  if (schoolId != null) query.schoolId = schoolId
  if (status != null) query.status = status
  return get('/wechatapi/activities', query, { auth: false })
}

// 我报名的活动（需登录，PageResult<ActivityVO>）
export function fetchMyActivities(page = 1, size = 20) {
  return get('/wechatapi/activities/mine', { page, size })
}

// 活动详情（ActivityVO）
export function fetchActivityDetail(id) {
  return get('/wechatapi/activities/' + id, null, { auth: false })
}

// 报名参加（ActivityParticipantVO）
export function joinActivity(id) {
  return post('/wechatapi/activities/' + id + '/join')
}
