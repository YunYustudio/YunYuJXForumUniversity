import request from '@/utils/http'

/** 论坛用户分页 */
export function fetchForumUserPage(params: Api.ForumUser.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.ForumUser.UserItem>>({
    url: '/forum-users',
    params
  })
}

/** 论坛用户详情 */
export function fetchForumUserDetail(userId: number) {
  return request.get<Api.ForumUser.UserItem>({
    url: `/forum-users/${userId}`
  })
}

/** 新增论坛用户（后台手动建档） */
export function fetchCreateForumUser(params: Api.ForumUser.CreateParams) {
  return request.post<Api.ForumUser.UserItem>({
    url: '/forum-users',
    params,
    showSuccessMessage: true
  })
}

/** 编辑论坛用户资料 */
export function fetchUpdateForumUser(userId: number, params: Api.ForumUser.UpdateParams) {
  return request.put<Api.ForumUser.UserItem>({
    url: `/forum-users/${userId}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除论坛用户（软删） */
export function fetchDeleteForumUser(userId: number) {
  return request.del<null>({
    url: `/forum-users/${userId}`,
    showSuccessMessage: true
  })
}

/** 授权/撤销论坛管理员 */
export function fetchUpdateForumUserRole(userId: number, params: Api.ForumUser.RoleParams) {
  return request.put<null>({
    url: `/forum-users/${userId}/role`,
    params,
    showSuccessMessage: true
  })
}

/** 变更用户状态 */
export function fetchUpdateForumUserStatus(userId: number, params: Api.ForumUser.StatusParams) {
  return request.put<null>({
    url: `/forum-users/${userId}/status`,
    params,
    showSuccessMessage: true
  })
}
