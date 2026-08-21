// 展示层格式化工具（金额/时间/计数），页面与组件统一复用，禁止重复手写。

// 分 → 元字符串，如 1990 → "¥19.90"
export function formatFen(fen) {
  if (fen == null) return '¥0.00'
  const n = Number(fen) / 100
  return '¥' + n.toFixed(2)
}

// 时间戳(ms) → 'YYYY-MM-DD HH:mm'
export function formatDateTime(ts) {
  if (!ts) return ''
  const d = new Date(Number(ts))
  const p = (x) => (x < 10 ? '0' + x : '' + x)
  return (
    d.getFullYear() +
    '-' +
    p(d.getMonth() + 1) +
    '-' +
    p(d.getDate()) +
    ' ' +
    p(d.getHours()) +
    ':' +
    p(d.getMinutes())
  )
}

// 时间戳(ms) → 相对时间（刚刚 / x分钟前 / x小时前 / x天前 / 日期）
export function fromNow(ts) {
  if (!ts) return ''
  const diff = Date.now() - Number(ts)
  if (diff < 60 * 1000) return '刚刚'
  if (diff < 60 * 60 * 1000) return Math.floor(diff / (60 * 1000)) + '分钟前'
  if (diff < 24 * 60 * 60 * 1000) return Math.floor(diff / (60 * 60 * 1000)) + '小时前'
  if (diff < 7 * 24 * 60 * 60 * 1000) return Math.floor(diff / (24 * 60 * 60 * 1000)) + '天前'
  return formatDateTime(ts).slice(0, 10)
}

// 大数友好显示：1200 → "1.2k"
export function formatCount(n) {
  const num = Number(n) || 0
  if (num < 10000) return '' + num
  return (num / 10000).toFixed(1) + 'w'
}
