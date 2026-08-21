// 举报模块（api/report.js）
// 网关路径前缀 /wechatapi/report → 后端 /api/report
import { post, get } from '@/utils/request'

// 提交举报（ReportCreateRequest: targetType=post|comment, targetId, reason=spam|porn|illegal|abuse|other, description? → Long）
export function createReport(payload) {
  return post('/wechatapi/report', payload)
}

// 我的举报（PageResult<ReportVO>，含处理状态与备注）
export function fetchMyReports(page = 1, size = 20) {
  return get('/wechatapi/report/mine', { page, size })
}

// 我的举报详情（ReportVO 含被举报内容摘要、作者与被举报内容是否下架）
export function fetchReportDetail(reportId) {
  return get('/wechatapi/report/' + reportId)
}
