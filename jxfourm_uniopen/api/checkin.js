// 签到模块（api/checkin.js）
// 网关路径前缀 /wechatapi/checkin → 后端 /api/checkin
import { get, post } from '@/utils/request'

// 签到（UserCheckinVO）
export function checkin() {
  return post('/wechatapi/checkin')
}

// 签到状态（本月日历 + 连续天数，CheckinStatusVO）
export function fetchCheckinStatus() {
  return get('/wechatapi/checkin/status')
}
