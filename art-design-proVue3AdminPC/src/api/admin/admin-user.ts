import request from '@/utils/http'

/** 管理员分页 */
export function fetchAdminUserPage(params: Api.AdminUser.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.AdminUser.Item>>({
    url: '/users',
    params
  })
}

/** 管理员详情 */
export function fetchAdminUserDetail(id: number) {
  return request.get<Api.AdminUser.Item>({
    url: `/users/${id}`
  })
}

/** 新建管理员 */
export function fetchCreateAdminUser(params: Api.AdminUser.CreateParams) {
  return request.post<null>({
    url: '/users',
    params,
    showSuccessMessage: true
  })
}

/** 编辑管理员 */
export function fetchUpdateAdminUser(id: number, params: Api.AdminUser.UpdateParams) {
  return request.put<null>({
    url: `/users/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除管理员（软删） */
export function fetchDeleteAdminUser(id: number) {
  return request.del<null>({
    url: `/users/${id}`,
    showSuccessMessage: true
  })
}
