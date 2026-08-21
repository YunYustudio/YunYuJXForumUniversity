// 校园指南模块（api/guide.js）
// 网关路径前缀 /wechatapi/guide → 后端 /api/guide（游客可访问）
import { get } from '@/utils/request'

// 校园指南（module 可选 → PageResult<CampusGuideVO>）
export function fetchGuides(params) {
  const { schoolId, campusId, module, page = 1, size = 50 } = params || {}
  const query = { page, size }
  if (schoolId != null) query.schoolId = schoolId
  if (campusId != null) query.campusId = campusId
  if (module != null) query.module = module
  return get('/wechatapi/guide', query, { auth: false })
}
