// 跑腿订单模块（api/errand.js）
// 网关路径前缀 /wechatapi/errand → 后端 /api/errand
import { post, get, del } from '@/utils/request'

// 发布跑腿订单（ErrandOrderCreateRequest → ErrandOrderVO）
export function createOrder(payload) {
  return post('/wechatapi/errand/order', payload)
}

// 支付下单（ErrandOrderPayVO：含微信调起支付参数）
export function payOrder(orderId) {
  return post('/wechatapi/errand/order/' + orderId + '/pay')
}

// 接单（ErrandOrderVO）
export function acceptOrder(orderId) {
  return post('/wechatapi/errand/order/' + orderId + '/accept')
}

// 开始执行（ErrandOrderVO）
export function startOrder(orderId) {
  return post('/wechatapi/errand/order/' + orderId + '/start')
}

// 订单详情（游客可访问，ErrandOrderVO；登录态下额外返回 owner/runnerOwner 归属标记，故有 token 就带上）
export function fetchOrderDetail(orderId) {
  return get('/wechatapi/errand/order/' + orderId, null, { auth: 'optional', silent: true })
}

// 提交完成凭证（ErrandDeliverRequest → ErrandOrderVO）
export function deliverOrder(orderId, payload) {
  return post('/wechatapi/errand/order/' + orderId + '/deliver', payload || {})
}

// 确认收货（ErrandTransferVO：可能需拉起确认收款）
export function confirmOrder(orderId) {
  return post('/wechatapi/errand/order/' + orderId + '/confirm')
}

// 取消订单（ErrandCancelRequest → Void）
export function cancelOrder(orderId, reason) {
  const body = {}
  if (reason != null) body.reason = reason
  return post('/wechatapi/errand/order/' + orderId + '/cancel', body)
}

// 跑腿大厅（ErrandOrderQuery 继承 PageQuery → PageResult<ErrandOrderVO>）
// 游客可浏览；登录态额外返回 owner 等归属标记。
export function fetchErrandFeed(params) {
  const { schoolId, campusId, keyword, page = 1, size = 20 } = params || {}
  const query = { page, size }
  if (schoolId != null) query.schoolId = schoolId
  if (campusId != null) query.campusId = campusId
  if (keyword != null) query.keyword = keyword
  return get('/wechatapi/errand/feed', query, { auth: 'optional', silent: true })
}

// 我的订单（role=publisher|runner → PageResult<ErrandOrderVO>）
export function fetchMyOrders(role, page = 1, size = 20) {
  return get('/wechatapi/errand/my', { role, page, size })
}
