import request from '@/utils/http'

/** 公告列表 */
export function fetchBroadcastPage(params: Api.Broadcast.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Broadcast.Item>>({
    url: '/notifications/broadcast',
    params
  })
}

/** 新建公告 */
export function fetchCreateBroadcast(params: Api.Broadcast.SaveParams) {
  return request.post<null>({
    url: '/notifications/broadcast',
    params,
    showSuccessMessage: true
  })
}

/** 编辑公告 */
export function fetchUpdateBroadcast(id: number, params: Api.Broadcast.SaveParams) {
  return request.put<null>({
    url: `/notifications/broadcast/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除公告（软删） */
export function fetchDeleteBroadcast(id: number) {
  return request.del<null>({
    url: `/notifications/broadcast/${id}`,
    showSuccessMessage: true
  })
}

/** 启用/停用公告 */
export function fetchToggleBroadcast(id: number, enabled: number) {
  return request.put<null>({
    url: `/notifications/broadcast/${id}/enabled`,
    params: { enabled },
    showSuccessMessage: true
  })
}
