// 跑腿员模块（api/runner.js）
// 网关路径前缀 /wechatapi/runner → 后端 /api/runner
import { post, get } from '@/utils/request'

// 提交校园认证（RunnerCertifyRequest: schoolId, campusId?, studentId → RunnerProfileVO）
export function certifyCampus(payload) {
  return post('/wechatapi/runner/certify', payload)
}

// 提交实名认证（RealnameCertifyRequest: realName, idCard, consentVersion → RunnerProfileVO）
export function certifyRealname(payload) {
  return post('/wechatapi/runner/realname', payload)
}

// 我的跑腿员档案（RunnerProfileVO）
export function fetchRunnerProfile() {
  return get('/wechatapi/runner/profile')
}
