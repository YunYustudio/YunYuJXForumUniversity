// 业务码定义，与后端 yunyu-common ResultCode.java 枚举一一对应。
// 前端只需关心：成功码 + 会话失效类（按 401 处理）。

// 成功：R.isSuccess() 判定 code === 'SUCCESS'
export const RESULT_SUCCESS = 'SUCCESS'

// 会话失效类：请求层统一按 401 处理（触发静默重登 / 跳登录 / 游客链路静默返回）
export const AUTH_INVALID_CODES = [
  'AUTH_TOKEN_MISSING', // 未登录
  'AUTH_TOKEN_INVALID', // 登录凭证无效
  'AUTH_TOKEN_EXPIRED', // 登录已过期
  'AUTH_FORBIDDEN' // 无权访问
]

export function isSuccess(code) {
  return code === RESULT_SUCCESS
}

export function isAuthInvalid(code) {
  return AUTH_INVALID_CODES.indexOf(code) !== -1
}

// 常用业务码（前端按需判断，无需穷举）
export const BIZ_CODE = {
  POST_BLOCKED: 'BIZ_POST_BLOCKED',
  COMMENT_BLOCKED: 'BIZ_COMMENT_BLOCKED',
  CAMPUS_NOT_CERTIFIED: 'BIZ_CAMPUS_NOT_CERTIFIED',
  CAMPUS_NOT_MATCH: 'BIZ_CAMPUS_NOT_MATCH',
  RUNNER_NOT_CERTIFIED: 'BIZ_RUNNER_NOT_CERTIFIED',
  RUNNER_NOT_REALNAMED: 'BIZ_RUNNER_NOT_REALNAMED',
  REVIEW_DUPLICATED: 'BIZ_REVIEW_DUPLICATED',
  COUPON_SOLD_OUT: 'COUPON_SOLD_OUT',
  POINTS_BALANCE_NOT_ENOUGH: 'POINTS_BALANCE_NOT_ENOUGH'
}
