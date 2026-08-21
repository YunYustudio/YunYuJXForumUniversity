import request from '@/utils/http'

/** 管理员登录 */
export function fetchAdminLogin(params: Api.Auth.LoginParams) {
  return request.post<Api.Auth.LoginResult>({
    url: '/login',
    params,
    showErrorMessage: true
  })
}

/** 获取当前登录管理员信息 */
export function fetchAdminProfile() {
  return request.get<Api.Auth.LoginResult>({
    url: '/profile'
  })
}

/** 修改本人密码 */
export function fetchChangePassword(params: Api.Auth.ChangePasswordParams) {
  return request.put<null>({
    url: '/password',
    params,
    showSuccessMessage: true
  })
}
