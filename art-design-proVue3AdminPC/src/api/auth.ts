import { fetchAdminLogin, fetchAdminProfile, fetchChangePassword } from './admin/auth'

/** 管理员登录 */
export function fetchLogin(params: Api.Auth.LoginParams) {
  return fetchAdminLogin(params)
}

/** 获取当前登录管理员信息 */
export function fetchGetUserInfo() {
  return fetchAdminProfile()
}

/** 修改本人密码 */
export { fetchChangePassword }
