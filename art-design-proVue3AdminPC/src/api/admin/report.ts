import request from '@/utils/http'

/** 举报分页 */
export function fetchReportPage(params: Api.Report.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Report.Item>>({
    url: '/report',
    params
  })
}

/** 举报详情 */
export function fetchReportDetail(reportId: number) {
  return request.get<Api.Report.Item>({
    url: `/report/${reportId}`
  })
}

/** 处理举报 */
export function fetchHandleReport(reportId: number, params: Api.Report.HandleParams) {
  return request.put<null>({
    url: `/report/${reportId}/handle`,
    params,
    showSuccessMessage: true
  })
}
