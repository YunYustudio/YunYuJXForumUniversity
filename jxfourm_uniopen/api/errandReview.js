// 跑腿评价模块（api/errandReview.js）
// 网关路径前缀 /wechatapi/errand → 后端 /api/errand
import { post, put } from '@/utils/request'

// 发单人评价订单（ErrandReviewCreateRequest → ErrandReviewVO）
export function createReview(orderId, payload) {
  return post('/wechatapi/errand/order/' + orderId + '/review', payload)
}

// 跑腿员回复评价（ErrandReviewReplyRequest: {runnerReply} → Void）
export function replyReview(reviewId, runnerReply) {
  return put('/wechatapi/errand/review/' + reviewId + '/reply', { runnerReply })
}
