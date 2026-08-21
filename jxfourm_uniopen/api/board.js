// 板块模块（api/board.js）
// 网关路径前缀 /wechatapi/boards → 后端 /api/boards（游客可访问，List<BoardVO>）
import { get } from '@/utils/request'

export function fetchBoards() {
  return get('/wechatapi/boards', null, { auth: false })
}
