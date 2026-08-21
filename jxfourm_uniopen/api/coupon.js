// 优惠券模块（api/coupon.js）
// 网关路径前缀 /wechatapi/coupons → 后端 /api/coupons（模板列表游客可访问）
import { get, post } from '@/utils/request'

// 优惠券模板列表（PageResult<CouponTemplateVO>）
export function fetchCouponTemplates(page = 1, size = 20) {
  return get('/wechatapi/coupons', { page, size }, { auth: false })
}

// 领取优惠券（CouponTemplateVO.id → UserCouponVO）
export function claimCoupon(templateId) {
  return post('/wechatapi/coupons/' + templateId + '/claim')
}

// 我的优惠券（status=available|used|expired → PageResult<UserCouponVO>）
export function fetchMyCoupons(status, page = 1, size = 20) {
  const query = { page, size }
  if (status != null) query.status = status
  return get('/wechatapi/coupons/mine', query)
}
