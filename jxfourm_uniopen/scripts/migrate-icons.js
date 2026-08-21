# -*- coding: utf-8 -*-
import os, re, glob
root = r"d:\返乡创业工作2026努力进行中\GITEE主要业务源码\JX蕴宇高校论坛系统\jxfourm_uniopen"

M = {
    'chevronLeft': 'icon-arrow-left',
    'chevronRight': 'icon-arrow-right',
    'chevronsUpDown': 'icon-arrow-updown',
    'search': 'icon-search',
    'bell': 'icon-bell',
    'ellipsisVertical': 'icon-dots-v',
    'pencil': 'icon-pencil',
    'heart': 'icon-heart',
    'heartActive': 'icon-heart-active',
    'messageCircle': 'icon-message',
    'star': 'icon-star',
    'alertTriangle': 'icon-alert',
    'info': 'icon-info',
    'lock': 'icon-lock',
    'shieldCheckTeal': 'icon-shield-check',
}

files = []
for d in ("pages", "components"):
    for f in glob.glob(os.path.join(root, d, "**", "*.vue"), recursive=True):
        files.append(f)

TOK = re.compile(r'\bicons\.(%s)\b' % '|'.join(re.escape(k) for k in M))

def replace_tokens(src):
    def h(m):
        name = m.group(1)
        return "iconfontIcons['%s']" % M[name]
    # 长名优先，避免 heartActive 被 heart 前缀覆盖
    names = sorted(M.keys(), key=len, reverse=True)
    for name in names:
        src = src.replace('icons.%s' % name, "iconfontIcons['%s']" % M[name])
    return src

changed = []
for f in files:
    src = open(f, encoding="utf-8").read()
    orig = src
    src = replace_tokens(src)
    # import 处理
    has_if = "import iconfontIcons from '@/utils/iconfont-icons.js'" in src
    if has_if:
        src = re.sub(r"(?m)^\s*import icons from ['\"]@/utils/icons\.js['\"]\s*\n?", "", src)
    else:
        src = src.replace("import icons from '@/utils/icons.js'",
                          "import iconfontIcons from '@/utils/iconfont-icons.js'")
    if src != orig:
        open(f, "w", encoding="utf-8", newline="\n").write(src)
        changed.append(os.path.relpath(f, root))

print("已修改:", len(changed))
for c in changed:
    print(" -", c)

# 终检：全项目是否还有 icons.js 引用 / icons. 令牌
print("\n== 残余 icons. 引用 ==")
bad = 0
for f in files:
    src = open(f, encoding="utf-8").read()
    for m in re.finditer(r'\bicons\.(?!js\b)[A-Za-z]+', src):
        print(f, "->", m.group(0)); bad += 1
    if "utils/icons.js" in src:
        print(f, "LEFTOVER import icons.js"); bad += 1
print("残余项:", bad)