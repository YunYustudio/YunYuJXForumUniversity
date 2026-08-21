// 探活模块（api/hello.js）
// 用于联调确认网关可达（GET /wechatapi/hello → 任意成功信封）
import { get } from '@/utils/request'

export function ping() {
  return get('/wechatapi/hello', null, { auth: false })
}
