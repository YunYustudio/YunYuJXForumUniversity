/**
 * 从阿里 iconfont.js 自动生成 utils/iconfont-icons.js
 * 规则：
 * 1. 读取 ../docs/unused-static-assets/iconfont/iconfont.js（项目根的上一级 docs 目录）里的 SVG symbol 字符串
 * 2. 每个 <symbol id="icon-xxx" viewBox="..."> 拆成独立 SVG
 * 3. 保留原始多色 fill，输出 data:image/svg+xml Data URI
 * 4. 小程序用 <image :src="iconfontIcons['icon-xxx']"> 渲染，避免字体方式丢失彩色
 *
 * 用法（在项目根目录执行）：
 *   node scripts/generate-iconfont-icons.js
 */

const fs = require('fs')
const path = require('path')

const PROJECT_ROOT = path.resolve(__dirname, '..')
const INPUT = path.resolve(PROJECT_ROOT, '..', 'docs/unused-static-assets/iconfont/iconfont.js')
const OUTPUT = path.join(PROJECT_ROOT, 'utils/iconfont-icons.js')

// 若阿里图标里某些 path 的 fill 为空（例如评论图标），可在此指定兜底颜色。
// 当前设为与 $jx-color-aux 一致的 #6B7280，避免黑色过于突兀。
const FILL_FALLBACK = '#6B7280'

function escapeAttr(str) {
  return str.replace(/"/g, '&quot;')
}

function toDataUri(svg) {
  return `data:image/svg+xml,${encodeURIComponent(svg)}`
}

function extractSvgString(source) {
  // iconfont.js 格式：window._iconfont_svg_string_xxxx='<svg>...</svg>';(function(){...})();
  const startMarker = "_iconfont_svg_string_"
  const startIdx = source.indexOf(startMarker)
  if (startIdx === -1) throw new Error('找不到 _iconfont_svg_string_ 标记')

  const quoteOpen = source.indexOf("'", startIdx)
  if (quoteOpen === -1) throw new Error('找不到 SVG 字符串起始单引号')

  // 找与起始单引号配对的结束单引号（跳过分号）
  let quoteClose = source.indexOf("';", quoteOpen + 1)
  if (quoteClose === -1) quoteClose = source.indexOf("'", quoteOpen + 1)
  if (quoteClose === -1) throw new Error('找不到 SVG 字符串结束单引号')

  return source.slice(quoteOpen + 1, quoteClose)
}

function parseSymbols(svgString) {
  const symbols = []
  // 非贪婪匹配每个 symbol
  const symbolRegex = /<symbol\s+([^>]*?)>([\s\S]*?)<\/symbol>/g
  let m
  while ((m = symbolRegex.exec(svgString)) !== null) {
    const attrs = m[1]
    const inner = m[2]

    const idMatch = attrs.match(/id="([^"]+)"/)
    const viewBoxMatch = attrs.match(/viewBox="([^"]+)"/)
    if (!idMatch) continue

    symbols.push({
      id: idMatch[1],
      viewBox: viewBoxMatch ? viewBoxMatch[1] : '0 0 1024 1024',
      inner: inner.trim()
    })
  }
  return symbols
}

function buildSvg(symbol) {
  let inner = symbol.inner
  if (FILL_FALLBACK) {
    // 仅当 fill="" 或 path 完全没有 fill 属性时注入兜底色（谨慎替换）
    inner = inner
      .replace(/fill=""/g, `fill="${FILL_FALLBACK}"`)
      .replace(/<path\s+([^>]*?)>/g, (match, p1) => {
        if (/\sfill=/.test(p1)) return match
        return `<path ${p1} fill="${FILL_FALLBACK}">`
      })
  }

  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="${escapeAttr(symbol.viewBox)}">${inner}</svg>`
}

function generate() {
  if (!fs.existsSync(INPUT)) {
    console.error('❌ 输入文件不存在:', INPUT)
    process.exit(1)
  }

  const source = fs.readFileSync(INPUT, 'utf8')
  const svgString = extractSvgString(source)
  const symbols = parseSymbols(svgString)

  if (symbols.length === 0) {
    console.error('❌ 未解析到任何 <symbol>')
    process.exit(1)
  }

  const lines = symbols.map((s) => {
    const uri = toDataUri(buildSvg(s))
    return `  "${s.id}": "${uri}"`
  })

  const output = `// 自动生成：从 ../docs/unused-static-assets/iconfont/iconfont.js 提取各 <symbol> 原始多色 SVG，还原矢量图标本色。
// 图标均为「彩色 SVG data-URI」(mp-weixin 真机用 <image> 渲染，保留矢量原色，禁字体方式)。
// 发布按钮用 icon-weibiaoti-1(e616, 蓝圆+白加号, 自含圆形按钮视觉)；不再需要白版变体。
// 重新生成：node scripts/generate-iconfont-icons.js
//
// 业务语义映射（阿里图标名 → 用途）：
//   icon-dianzan2(已点赞 fafc) / icon-dianzan(未点赞 e606)
//   icon-Filled_Star(已收藏 e607) / icon-shoucang(未收藏 e625)
//   icon-pinglun(评论 e60c) / icon-rebang(首页热榜 e7c8)
export default {
${lines.join(',\n')}
}
`

  fs.writeFileSync(OUTPUT, output, 'utf8')
  console.log(`✅ 已生成 ${OUTPUT}，共 ${symbols.length} 个图标`)
  console.log('图标列表:', symbols.map((s) => s.id).join(', '))
}

generate()
