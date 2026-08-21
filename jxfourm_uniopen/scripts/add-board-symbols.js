/**
 * 把 utils/board-icons.js 的 16 个板块图标（lucide stroke，主色 #2B7A8F）注入
 * static/iconfont/iconfont.js 为 <symbol id="icon-board-<key>">，并重生成 iconfont-icons.js。
 * 之后 board.vue 的 iconSrc 改从 iconfontIcons['icon-board-'+name] 取用。
 */
const fs = require('fs')
const path = require('path')

const ROOT = path.resolve(__dirname, '..')
const ICONFONT = path.join(ROOT, 'static/iconfont/iconfont.js')
const BOARD = path.join(ROOT, 'utils/board-icons.js')

const PRIMARY = '#2B7A8F'
const PRES = `fill="none" stroke="${PRIMARY}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"`

function buildSymbol(id, inner) {
  return `<symbol id="${id}" viewBox="0 0 24 24"><g ${PRES}>${inner}</g></symbol>`
}

const boardSrc = fs.readFileSync(BOARD, 'utf8')
const re = /['"]([A-Za-z0-9-]+)['"]\s*:\s*'data:image\/svg\+xml,([^']+)'/g
const NEW = []
let m
while ((m = re.exec(boardSrc)) !== null) {
  const key = m[1]
  const svg = decodeURIComponent(m[2])
  const start = svg.indexOf('>') + 1
  const end = svg.lastIndexOf('</svg>')
  let inner = svg.slice(start, end).trim()
  inner = inner.replace(/currentColor/g, PRIMARY)
  NEW.push(buildSymbol('icon-board-' + key, inner))
}
if (NEW.length === 0) throw new Error('未从 board-icons.js 解析到图标')

let src = fs.readFileSync(ICONFONT, 'utf8')
// 移除已存在同名 symbol（幂等）
for (const s of NEW) {
  const id = (s.match(/id="([^"]+)"/) || [])[1]
  src = src.replace(new RegExp(`<symbol id="${id}"[\\s\\S]*?</symbol>\\s*`), '')
}
const lastIdx = src.lastIndexOf('</symbol>')
const insert = '\n' + NEW.join('\n')
src = src.slice(0, lastIdx + '</symbol>'.length) + insert + src.slice(lastIdx + '</symbol>'.length)
fs.writeFileSync(ICONFONT, src, 'utf8')
console.log('✅ 已注入', NEW.length, '个板块符号:', NEW.map((x) => (x.match(/id="([^"]+)"/) || [])[1]).join(', '))