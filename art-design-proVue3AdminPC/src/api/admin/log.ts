import request from '@/utils/http'

/** 操作日志分页 */
export function fetchLogPage(params: Api.Log.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Log.Item>>({
    url: '/logs',
    params
  })
}
