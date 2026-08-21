import request from '@/utils/http'

/** 轮播图列表 */
export function fetchBannerPage(params: Api.Banner.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Banner.Item>>({
    url: '/banner',
    params
  })
}

/** 新建轮播图 */
export function fetchCreateBanner(params: Api.Banner.SaveParams) {
  return request.post<null>({
    url: '/banner',
    params,
    showSuccessMessage: true
  })
}

/** 编辑轮播图 */
export function fetchUpdateBanner(id: number, params: Api.Banner.SaveParams) {
  return request.put<null>({
    url: `/banner/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除轮播图（软删） */
export function fetchDeleteBanner(id: number) {
  return request.del<null>({
    url: `/banner/${id}`,
    showSuccessMessage: true
  })
}