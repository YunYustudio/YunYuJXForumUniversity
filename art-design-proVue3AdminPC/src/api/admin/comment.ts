import request from '@/utils/http'

/** 评论分页 */
export function fetchCommentPage(params: Api.Comment.QueryParams) {
  return request.get<Api.Common.JxPageResult<Api.Comment.Item>>({
    url: '/comment',
    params
  })
}

/** 删除评论 */
export function fetchDeleteComment(commentId: number, params: Api.Comment.DeleteParams) {
  return request.del<null>({
    url: `/comment/${commentId}`,
    params,
    showSuccessMessage: true
  })
}
