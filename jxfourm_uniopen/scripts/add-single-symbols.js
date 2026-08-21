/**
 * 把 utils/icons.js 中的单色图标字形作为新 <symbol> 注入 static/iconfont/iconfont.js。
 * 注意：用户已更新官方 iconfont.js，本脚本只补官方缺失的通用字形；
 *   返回← 用官方 icon-fanhui、打勾✓ 用官方 icon-dagou、右手箭头 用官方 icon-shoushi_shouzhi_you，
 *   icon-qq/icon-weixin 为官方群组品牌图标 —— 均不再手造。
 * 执行后 node scripts/generate-iconfont-icons.js 重新生成 utils/iconfont-icons.js。
 */
const fs = require('fs')
const path = require('path')

const ROOT = path.resolve(__dirname, '..')
const FILE = path.join(ROOT, 'static/iconfont/iconfont.js')

const VIEW = '0 0 24 24'
const sym = (id, inner) =>
  `<symbol id="${id}" viewBox="${VIEW}">${inner}</symbol>`

const S =
  'fill="none" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"'

const NEW = [
  sym('icon-arrow-right', `<path d="m9 18 6-6-6-6" fill="none" stroke="#9AA3AF" ${S}/>`),
  sym('icon-arrow-updown', `<path d="m7 15 5 5 5-5M7 9l5-5 5 5" fill="none" stroke="#9AA3AF" ${S}/>`),
  sym('icon-search', `<path d="M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16m10 2-4.35-4.35" fill="none" stroke="#9AA3AF" ${S}/>`),
  sym('icon-bell', `<path fill="#9AA3AF" d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9M13.73 21a2 2 0 0 1-3.46 0"/>`),
  sym('icon-dots-v', `<path fill="#9AA3AF" d="M12 13a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm0-7a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm0 14a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3z"/>`),
  sym('icon-pencil', `<path d="M12 20h9 M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4Z" fill="none" stroke="#9CA3AF" ${S}/>`),
  sym('icon-heart', `<path fill="#6B7280" d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2.5 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/>`),
  sym('icon-heart-active', `<path fill="#2B7A8F" d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2.5 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/>`),
  sym('icon-message', `<path fill="#6B7280" d="M7.9 20A9 9 0 1 0 4 16.1L2 22Z"/>`),
  sym('icon-star', `<path fill="#6B7280" d="m12 2 3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z"/>`),
  sym('icon-alert', `<path d="M10.29 3.86 1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0zM12 9v4M12 17h.01" fill="none" stroke="#FF9500" ${S}/>`),
  sym('icon-info', `<path d="M12 16v-4M12 8h.01M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z" fill="none" stroke="#2B7A8F" ${S}/>`),
  sym('icon-lock', `<path d="M19 11H5a2 2 0 0 0-2 2v7a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7a2 2 0 0 0-2-2zM7 11V7a5 5 0 0 1 10 0v4" fill="none" stroke="#2B7A8F" ${S}/>`),
  sym('icon-shield-check', `<path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10zM9 12l2 2 4-4" fill="none" stroke="#2B7A8F" ${S}/>`),
]

let src = fs.readFileSync(FILE, 'utf8')
// 幂等：若已注入过则先移除旧的对应 symbol，避免重复
for (const s of NEW) {
  const id = (s.match(/id="([^"]+)"/) || [])[1]
  const re = new RegExp(`<symbol id="${id}"[\\s\\S]*?</symbol>\\s*`)
  src = src.replace(re, '')
}
const lastIdx = src.lastIndexOf('</symbol>')
if (lastIdx === -1) throw new Error('未找到 </symbol>')
const insert = '\n  ' + NEW.join('\n  ')
src = src.slice(0, lastIdx + '</symbol>'.length) + insert + src.slice(lastIdx + '</symbol>'.length)
fs.writeFileSync(FILE, src, 'utf8')
console.log('✅ 已注入', NEW.length, '个官方缺失字形:', NEW.map((x) => (x.match(/id="([^"]+)"/) || [])[1]).join(', '))