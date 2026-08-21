// 公告模块（api/broadcast.js）
// 网关路径前缀 /wechatapi/notifications/broadcast → 后端 /api/notifications/broadcast（游客可访问）
import { get } from '@/utils/request'

// 公告列表（PageResult<BroadcastVO>）
export function fetchBroadcasts(params) {
  const { schoolId, campusId, page = 1, size = 20 } = params || {}
  const query = { page, size }
  if (schoolId != null) query.schoolId = schoolId
  if (campusId != null) query.campusId = campusId
  return get('/wechatapi/notifications/broadcast', query, { auth: false })
}
