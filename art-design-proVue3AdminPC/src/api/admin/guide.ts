import request from '@/utils/http'

/** 校园指南内容列表 */
export function fetchGuidePage(params: Api.Guide.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Guide.Item>>({
    url: '/guide',
    params
  })
}

/** 新建内容 */
export function fetchCreateGuide(params: Api.Guide.SaveParams) {
  return request.post<null>({
    url: '/guide',
    params,
    showSuccessMessage: true
  })
}

/** 编辑内容 */
export function fetchUpdateGuide(id: number, params: Api.Guide.SaveParams) {
  return request.put<null>({
    url: `/guide/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除内容（软删） */
export function fetchDeleteGuide(id: number) {
  return request.del<null>({
    url: `/guide/${id}`,
    showSuccessMessage: true
  })
}
