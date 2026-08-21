// 积分模块（api/points.js）
// 网关路径前缀 /wechatapi/points → 后端 /api/points
import { get, post } from '@/utils/request'

// 积分账户（PointsAccountVO：totalEarned/totalSpent/balance/frozen）
export function fetchPointsAccount() {
  return get('/wechatapi/points/account')
}

// 积分明细（PageResult<PointsRecordVO>）
export function fetchPointsRecords(page = 1, size = 20) {
  return get('/wechatapi/points/records', { page, size })
}

// 积分兑换（PointsExchangeRequest: templateId → UserCouponVO）
export function exchangePoints(templateId) {
  return post('/wechatapi/points/exchange', { templateId })
}
