/**
 * 后台管理通用格式化工具
 *
 * 提供时间戳、金额(分)、状态标签等统一格式化能力，
 * 避免各业务视图重复编写相同逻辑。
 */

/** 毫秒时间戳 → 本地时间字符串 */
export function formatTime(value?: number | string | null, fallback = '--'): string {
  if (value === null || value === undefined || value === '') return fallback
  const num = typeof value === 'string' ? Number(value) : value
  if (!Number.isFinite(num) || num <= 0) return fallback
  const d = new Date(num)
  if (Number.isNaN(d.getTime())) return fallback
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** 分 → 元（保留两位小数） */
export function formatFen(value?: number | null): string {
  if (value === null || value === undefined) return '--'
  return (value / 100).toFixed(2)
}

/** 分 → 元（带货币符号） */
export function formatFenMoney(value?: number | null): string {
  if (value === null || value === undefined) return '--'
  return `¥${(value / 100).toFixed(2)}`
}

/** 通用标签类型映射 */
export type TagType = 'success' | 'warning' | 'danger' | 'info' | 'primary'

/** 根据状态值返回 Element Plus 标签类型 */
export function tagTypeOf(status?: string | number, map?: Record<string, TagType>): TagType {
  if (!map) return 'info'
  return map[String(status)] || 'info'
}

/** 论坛用户状态 */
export const USER_STATUS_MAP: Record<string, TagType> = {
  active: 'success',
  disabled: 'warning',
  banned: 'danger'
}

export const USER_STATUS_TEXT: Record<string, string> = {
  active: '正常',
  disabled: '禁用',
  banned: '封禁'
}

/** 帖子状态 */
export const POST_STATUS_MAP: Record<string, TagType> = {
  published: 'success',
  pending: 'warning',
  blocked: 'danger',
  deleted: 'info'
}

export const POST_STATUS_TEXT: Record<string, string> = {
  published: '已发布',
  pending: '待审核',
  blocked: '已屏蔽',
  deleted: '已删除'
}

/** 帖子审核状态 */
export const POST_AUDIT_MAP: Record<string, TagType> = {
  pass: 'success',
  pending: 'warning',
  blocked: 'danger',
  review: 'info'
}

export const POST_AUDIT_TEXT: Record<string, string> = {
  pass: '通过',
  pending: '待审',
  blocked: '拦截',
  review: '人工复核'
}

/** 评论状态 */
export const COMMENT_STATUS_MAP: Record<string, TagType> = {
  visible: 'success',
  hidden: 'info',
  deleted: 'danger'
}

export const COMMENT_STATUS_TEXT: Record<string, string> = {
  visible: '正常',
  hidden: '隐藏',
  deleted: '已删除'
}

/** 举报状态 */
export const REPORT_STATUS_MAP: Record<string, TagType> = {
  pending: 'warning',
  processing: 'primary',
  resolved: 'success',
  dismissed: 'info',
  rejected: 'info'
}

export const REPORT_STATUS_TEXT: Record<string, string> = {
  pending: '待处理',
  processing: '处理中',
  resolved: '已处理',
  dismissed: '已驳回',
  rejected: '已驳回'
}

/** 跑腿订单状态 */
export const ERRAND_STATUS_MAP: Record<string, TagType> = {
  pending_payment: 'warning',
  waiting_runner: 'primary',
  accepted: 'primary',
  in_progress: 'primary',
  waiting_confirm: 'warning',
  transfer_processing: 'warning',
  completed: 'success',
  cancelled: 'info'
}

export const ERRAND_STATUS_TEXT: Record<string, string> = {
  pending_payment: '待支付',
  waiting_runner: '待接单',
  accepted: '已接单',
  in_progress: '进行中',
  waiting_confirm: '待确认',
  transfer_processing: '转单处理中',
  completed: '已完成',
  cancelled: '已取消'
}

/** 跑腿员认证状态 */
export const RUNNER_STATUS_MAP: Record<string, TagType> = {
  none: 'info',
  submitted: 'warning',
  approved: 'success',
  rejected: 'danger',
  deactivated: 'info'
}

export const RUNNER_STATUS_TEXT: Record<string, string> = {
  none: '未认证',
  submitted: '待审核',
  approved: '已认证',
  rejected: '已驳回',
  deactivated: '已停用'
}

/** 实名状态 */
export const REALNAME_STATUS_TEXT: Record<string, string> = {
  none: '未实名',
  submitted: '待审核',
  approved: '已实名',
  rejected: '已驳回'
}

/** 内容过滤规则类型 */
export const FILTER_RULE_TYPE_TEXT: Record<string, string> = {
  keyword: '关键词',
  prefix: '前缀',
  regex: '正则'
}

/** 内容过滤动作 */
export const FILTER_ACTION_TEXT: Record<string, string> = {
  block: '拦截',
  replace: '替换',
  review: '转人工'
}

/** 内容过滤范围 */
export const FILTER_SCOPE_TEXT: Record<string, string> = {
  all: '全部',
  post: '帖子',
  comment: '评论'
}

/** 优惠券类型 */
export const COUPON_TYPE_TEXT: Record<string, string> = {
  fixed: '满减券',
  percent: '折扣券'
}

/** 优惠券状态 */
export const COUPON_STATUS_MAP: Record<string, TagType> = {
  draft: 'info',
  active: 'success',
  expired: 'info',
  disabled: 'warning'
}

export const COUPON_STATUS_TEXT: Record<string, string> = {
  draft: '草稿',
  active: '生效中',
  expired: '已过期',
  disabled: '已停用'
}

/** 活动状态 */
export const ACTIVITY_STATUS_MAP: Record<string, TagType> = {
  draft: 'info',
  published: 'success',
  ended: 'info',
  cancelled: 'danger'
}

export const ACTIVITY_STATUS_TEXT: Record<string, string> = {
  draft: '草稿',
  published: '已发布',
  ended: '已结束',
  cancelled: '已取消'
}

/** 公告启用状态 */
export const BROADCAST_ENABLED_MAP: Record<string, TagType> = {
  '1': 'success',
  '0': 'info'
}

/** 指南状态 */
export const GUIDE_STATUS_TEXT: Record<string, string> = {
  draft: '草稿',
  published: '已发布',
  archived: '已归档'
}

/** 管理员/角色状态 */
export const ADMIN_STATUS_MAP: Record<string, TagType> = {
  active: 'success',
  disabled: 'warning'
}

export const ADMIN_STATUS_TEXT: Record<string, string> = {
  active: '启用',
  disabled: '停用'
}

/** 推送流水状态 */
export const PUSH_LOG_STATUS_MAP: Record<string, TagType> = {
  success: 'success',
  failed: 'danger',
  pending: 'warning'
}

export const PUSH_LOG_STATUS_TEXT: Record<string, string> = {
  success: '成功',
  failed: '失败',
  pending: '待发送'
}

/** 订阅发送状态 */
export const SUBSCRIBE_STATUS_MAP: Record<string, TagType> = {
  success: 'success',
  failed: 'danger',
  pending: 'warning'
}

export const SUBSCRIBE_STATUS_TEXT: Record<string, string> = {
  success: '成功',
  failed: '失败',
  pending: '待发送'
}

/** 操作日志模块 */
export const LOG_MODULE_TEXT: Record<string, string> = {
  admin: '管理员',
  'admin-user': '管理员账号',
  role: '角色',
  push: '推送',
  post: '帖子',
  comment: '评论',
  report: '举报',
  errand: '跑腿',
  runner: '跑腿员',
  school: '学校',
  board: '板块',
  coupon: '优惠券',
  activity: '活动',
  guide: '指南',
  broadcast: '公告'
}
