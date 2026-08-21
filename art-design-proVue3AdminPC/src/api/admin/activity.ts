import request from '@/utils/http'

/** 活动列表 */
export function fetchActivityPage(params: Api.Activity.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Activity.Item>>({
    url: '/activity',
    params
  })
}

/** 新建活动 */
export function fetchCreateActivity(params: Api.Activity.SaveParams) {
  return request.post<null>({
    url: '/activity',
    params,
    showSuccessMessage: true
  })
}

/** 编辑活动 */
export function fetchUpdateActivity(id: number, params: Api.Activity.SaveParams) {
  return request.put<null>({
    url: `/activity/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除活动（软删） */
export function fetchDeleteActivity(id: number) {
  return request.del<null>({
    url: `/activity/${id}`,
    showSuccessMessage: true
  })
}
