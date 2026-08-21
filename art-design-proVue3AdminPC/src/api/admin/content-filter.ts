import request from '@/utils/http'

/** 内容过滤规则分页 */
export function fetchContentFilterPage(params: Api.ContentFilter.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.ContentFilter.Item>>({
    url: '/content-filter',
    params
  })
}

/** 新增规则 */
export function fetchCreateContentFilter(params: Api.ContentFilter.SaveParams) {
  return request.post<null>({
    url: '/content-filter',
    params,
    showSuccessMessage: true
  })
}

/** 修改规则 */
export function fetchUpdateContentFilter(id: number, params: Api.ContentFilter.SaveParams) {
  return request.put<null>({
    url: `/content-filter/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除规则 */
export function fetchDeleteContentFilter(id: number) {
  return request.del<null>({
    url: `/content-filter/${id}`,
    showSuccessMessage: true
  })
}

/** 刷新规则缓存 */
export function fetchRefreshContentFilter() {
  return request.post<null>({
    url: '/content-filter/refresh',
    showSuccessMessage: true
  })
}
