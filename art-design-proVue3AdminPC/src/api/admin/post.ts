import request from '@/utils/http'

/** 帖子分页 */
export function fetchPostPage(params: Api.Post.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Post.Item>>({
    url: '/post',
    params
  })
}

/** 帖子详情（含审核详情） */
export function fetchPostDetail(postId: number) {
  return request.get<Api.Post.Item>({
    url: `/post/${postId}`
  })
}

/** 运营标记（置顶/精选/热门） */
export function fetchUpdatePostFlags(postId: number, params: Api.Post.FlagParams) {
  return request.put<null>({
    url: `/post/${postId}/flags`,
    params,
    showSuccessMessage: true
  })
}

/** 平台撤回 */
export function fetchRecallPost(postId: number, params: Api.Post.RejectParams) {
  return request.put<null>({
    url: `/post/${postId}/recall`,
    params,
    showSuccessMessage: true
  })
}

/** 审核帖子 */
export function fetchAuditPost(postId: number, params: Api.Post.StatusParams) {
  return request.put<null>({
    url: `/post/${postId}/status`,
    params,
    showSuccessMessage: true
  })
}
