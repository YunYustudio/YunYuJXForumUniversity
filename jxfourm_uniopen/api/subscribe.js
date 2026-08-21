// 订阅消息模块（api/subscribe.js）
// 网关路径前缀 /wechatapi/subscribe → 后端 /api/subscribe
import { get, post } from '@/utils/request'

// 订阅模板列表（List<SubscribeTemplateVO>，游客可访问）
export function fetchSubscribeTemplates() {
  return get('/wechatapi/subscribe/templates', null, { auth: false })
}

// 记录订阅授权结果（SubscribeLogRequest: subType 必填, accepted? 默认 true → Void）
export function logSubscribe(subType, accepted = true) {
  return post('/wechatapi/subscribe/log', { subType, accepted })
}
