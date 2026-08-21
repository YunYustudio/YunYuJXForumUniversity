import request from '@/utils/http'

/** 群绑定分页 */
export function fetchPushBindingPage(params: { page: number; size: number; chatId?: string; schoolId?: number }) {
  return request.get<Api.Common.JxPageResult<Api.Push.BindingItem>>({
    url: '/push/bindings',
    params
  })
}

/** 新增群绑定 */
export function fetchCreatePushBinding(params: Api.Push.BindingSaveParams) {
  return request.post<null>({
    url: '/push/bindings',
    params,
    showSuccessMessage: true
  })
}

/** 编辑群绑定 */
export function fetchUpdatePushBinding(id: number, params: Api.Push.BindingSaveParams) {
  return request.put<null>({
    url: `/push/bindings/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除群绑定（软删） */
export function fetchDeletePushBinding(id: number) {
  return request.del<null>({
    url: `/push/bindings/${id}`,
    showSuccessMessage: true
  })
}

/** 推送流水分页 */
export function fetchPushLogPage(params: { page: number; size: number; postId?: number; status?: string }) {
  return request.get<Api.Common.JxPageResult<Api.Push.PushLogItem>>({
    url: '/push/logs',
    params
  })
}

/** 手动补推 */
export function fetchPushRetry(params: Api.Push.RetryParams) {
  return request.post<null>({
    url: '/push/retry',
    params,
    showSuccessMessage: true
  })
}

/** 订阅流水分页 */
export function fetchSubscribeLogPage(params: { page: number; size: number; userId?: number; subType?: string; sendStatus?: string }) {
  return request.get<Api.Common.JxPageResult<Api.Push.SubscribeLogItem>>({
    url: '/push/subscribe-logs',
    params
  })
}

/** 订阅模板分页 */
export function fetchPushTemplatePage(params: { page: number; size: number }) {
  return request.get<Api.Common.JxPageResult<Api.Push.TemplateItem>>({
    url: '/push/templates',
    params
  })
}

/** 新建订阅模板 */
export function fetchCreatePushTemplate(params: Api.Push.TemplateSaveParams) {
  return request.post<null>({
    url: '/push/templates',
    params,
    showSuccessMessage: true
  })
}

/** 编辑订阅模板 */
export function fetchUpdatePushTemplate(id: number, params: Api.Push.TemplateSaveParams) {
  return request.put<null>({
    url: `/push/templates/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除订阅模板（软删） */
export function fetchDeletePushTemplate(id: number) {
  return request.del<null>({
    url: `/push/templates/${id}`,
    showSuccessMessage: true
  })
}
