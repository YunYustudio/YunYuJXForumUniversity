// 通知模块（api/notification.js）
// 网关路径前缀 /wechatapi/notifications → 后端 /api/notifications
import { get, put } from '@/utils/request'

// 通知列表（unread 为 1 时仅未读 → PageResult<NotificationVO>）
// 后端 unread 是 Integer（1=仅未读 / 0=仅已读 / 不传=全部），前端布尔必须转 1/0，否则类型转换失败。
export function fetchNotifications(params) {
  const { unread, page = 1, size = 20 } = params || {}
  const query = { page, size }
  if (unread === true) query.unread = 1
  else if (unread === false) query.unread = 0
  else if (unread === 1 || unread === 0) query.unread = unread
  return get('/wechatapi/notifications', query)
}

// 未读总数（Long）
export function fetchUnreadCount() {
  return get('/wechatapi/notifications/unread-count')
}

// 标记单条已读（Void）
export function markRead(id) {
  return put('/wechatapi/notifications/' + id + '/read')
}

// 全部已读（Void）
export function markAllRead() {
  return put('/wechatapi/notifications/read/all')
}
