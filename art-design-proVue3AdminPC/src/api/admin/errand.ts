import request from '@/utils/http'

/** 跑腿订单分页 */
export function fetchErrandPage(params: Api.Errand.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Errand.Item>>({
    url: '/errand',
    params
  })
}

/** 取消订单 */
export function fetchCancelErrand(orderId: number, params: Api.Errand.CancelParams) {
  return request.del<null>({
    url: `/errand/${orderId}`,
    params,
    showSuccessMessage: true
  })
}

/** 跑腿评价分页 */
export function fetchErrandReviewPage(params: Api.ErrandReview.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.ErrandReview.Item>>({
    url: '/errand/review',
    params
  })
}

/** 跑腿员分页 */
export function fetchRunnerPage(params: Api.Runner.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Runner.Item>>({
    url: '/runner',
    params
  })
}

/** 审核跑腿员认证 */
export function fetchAuditRunner(id: number, params: Api.Runner.CertifyParams) {
  return request.put<null>({
    url: `/runner/${id}`,
    params,
    showSuccessMessage: true
  })
}
