import request from '@/utils/http'

/** 板块列表（含停用） */
export function fetchBoardList() {
  return request.get<Api.Board.Item[]>({
    url: '/boards'
  })
}

/** 新增板块 */
export function fetchCreateBoard(params: Api.Board.SaveParams) {
  return request.post<null>({
    url: '/boards',
    params,
    showSuccessMessage: true
  })
}

/** 修改板块 */
export function fetchUpdateBoard(id: number, params: Api.Board.SaveParams) {
  return request.put<null>({
    url: `/boards/${id}`,
    params,
    showSuccessMessage: true
  })
}

/** 删除板块 */
export function fetchDeleteBoard(id: number) {
  return request.del<null>({
    url: `/boards/${id}`,
    showSuccessMessage: true
  })
}
