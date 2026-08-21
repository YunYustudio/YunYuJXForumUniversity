// 从设计稿《论坛规范页面.html》提取 9 章 32 条结构化数据，输出到 pages/forum-rules/rules-data.js
// 用法: node scripts/extract-forum-rules.js
const fs = require('fs')
const path = require('path')

const htmlPath = path.join(__dirname, '..', '..', 'docs', 'UIUX界面设计', '新版UI', '论坛规范页面.html')
const html = fs.readFileSync(htmlPath, 'utf8')

// 读取某元素包裹文本：marker 后首个 '>' 之后的文本，直到 '</div>'。CSS 单/双引号样式均免疫。
function textAt(marker, from) {
  const idx = html.indexOf(marker, from == null ? 0 : from)
  if (idx < 0) return ''
  const gt = html.indexOf('>', idx)
  const close = html.indexOf('</div>', gt)
  if (gt < 0 || close < 0) return ''
  return html.slice(gt + 1, close).replace(/\s+/g, ' ').trim()
}

const docName = textAt('data-pencil-name="文档名"')
const version = textAt('data-pencil-name="版本字"')
const date = textAt('data-pencil-name="施行日期"')
const intro = textAt('data-pencil-name="引言"')

const chapters = []
let chFrom = 0
while (true) {
  const chStart = html.indexOf('data-pencil-name="章-', chFrom)
  if (chStart < 0) break
  const title = textAt('data-pencil-name="章标题"', chStart)
  const chEnd = html.indexOf('data-pencil-name="章-', chStart + 1)
  const chRegionEnd = chEnd === -1 ? html.length : chEnd

  const items = []
  let itFrom = chStart
  while (true) {
    const itStart = html.indexOf('data-pencil-name="条-', itFrom)
    if (itStart < 0 || itStart >= chRegionEnd) break
    // 找本条条标题（紧随条-之后的本条内第一个条标题）
    const tStart = html.indexOf('data-pencil-name="条标题"', itStart)
    if (tStart < 0 || tStart >= chRegionEnd) break
    const title = textAt('data-pencil-name="条标题"', tStart)
    // 下一条起始，界定时终止区
    const nextIt = html.indexOf('data-pencil-name="条-', itStart + 1)
    const itemEnd = nextIt === -1 || nextIt > chRegionEnd ? chRegionEnd : nextIt
    // 收集该条内所有条内容文本
    const texts = []
    let cFrom = itStart
    while (true) {
      const cStart = html.indexOf('data-pencil-name="条内容"', cFrom)
      if (cStart < 0 || cStart >= itemEnd) break
      const t = textAt('data-pencil-name="条内容"', cStart)
      if (t) texts.push(t)
      cFrom = cStart + 'data-pencil-name="条内容"'.length
    }
    items.push({ title, content: texts })
    itFrom = itStart + 1
  }
  chapters.push({ title, items })
  chFrom = chStart + 1
}

const data = { docName, version, date, intro, chapters }
const js = '// 论坛规范页面数据(由 scripts/extract-forum-rules.js 从设计稿生成，勿手改)\n' +
  'export const forumRulesData = ' + JSON.stringify(data, null, 2) + '\n'
const outPath = path.join(__dirname, '..', 'pages', 'forum-rules', 'rules-data.js')
fs.writeFileSync(outPath, js, 'utf8')

console.log('生成完成 ->', outPath)
console.log('章节数:', chapters.length, '| intro:', intro ? intro.slice(0, 24) + '...' : 'EMPTY')
chapters.forEach((c) => console.log('  ', c.title, '(' + c.items.length + '条) [' + c.items[0].content.length + '段]'))