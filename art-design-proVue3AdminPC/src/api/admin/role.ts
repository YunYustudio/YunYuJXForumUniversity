import request from '@/utils/http'

/** 角色分页 */
export function fetchRolePage(params: Api.Role.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Role.Item>>({
    url: '/roles',
    params
  })
}

/** 启用角色下拉 */
export function fetchRoleOptions() {
  return request.get<Api.Role.Item[]>({
    url: '/roles/options'
  })
}

/** 角色详情 */
export function fetchRoleDetail(id: number) {
  return request.get<Api.Role.Item>({
    url: `/roles/${id}`
  })
}

/** 角色权限中文目录 */
export function fetchRolePermissionOptions() {
  return request.get<Api.Role.PermissionOption[]>({
    url: '/roles/permission-options'
  })
}

/** 新建角色 */
export function fetchCreateRole(params: Api.Role.CreateParams) {
  return request.post<null>({
    url: '/roles',
    params,
    showSuccessMessage: true
  })
}

/** 编辑角色 */
export function fetchUpdateRole(id: number, params: Api.Role.UpdateParams) {
  return request.put<null>({
    url: `/roles/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除角色（软删） */
export function fetchDeleteRole(id: number) {
  return request.del<null>({
    url: `/roles/${id}`,
    showSuccessMessage: true
  })
}
