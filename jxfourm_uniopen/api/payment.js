// 支付查询模块（api/payment.js）
// 网关路径前缀 /wechatapi/payment → 后端 /api/payment（读台账 / 按需微信查单号，不涉及资金变动）
import { get } from '@/utils/request'

// 支付结果同步查询（PaymentOrderVO）
export function syncPayment(outTradeNo) {
  return get('/wechatapi/payment/sync', { outTradeNo })
}

// 转账最新结果（businessType & businessId → PaymentTransferVO）
export function fetchLatestTransfer(businessType, businessId) {
  return get('/wechatapi/payment/transfer/latest', { businessType, businessId })
}

// 跑腿转账结果（ErrandTransferVO：含是否需要确认收款）
export function fetchErrandTransfer(orderId) {
  return get('/wechatapi/payment/errand/transfer', { orderId })
}
