import request from '@/utils/http'

/** 后台系统配置回显 */
export function fetchConfig() {
  return request.get<Api.Config.ViewParams>({
    url: '/config',
    showErrorMessage: false
  })
}

/** 维护系统配置 */
export function fetchUpdateConfig(params: Api.Config.UpdateParams) {
  return request.put<null>({
    url: '/config',
    params,
    showSuccessMessage: true
  })
}
