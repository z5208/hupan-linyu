import { readFileSync, writeFileSync, readdirSync, statSync } from 'node:fs'
import { resolve, dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const webapp = resolve(root, 'src', 'main', 'webapp')
const V = 'v=' + Date.now()

// 1) utils.js：版本号 + 全局错误提示（让"没反应"变成可见错误）
{
  const f = resolve(webapp, 'assets/js/utils.js')
  let s = readFileSync(f, 'utf8')
  if (!s.includes('HL_VERSION')) {
    s = s.replace("window.HL = window.HL || {}\n  Object.assign(window.HL, { DICT, fmt, store, escapeHtml, rel, toast, pick: fmt.pick, rand: fmt.rand, CTX })",
`window.HL = window.HL || {}
  Object.assign(window.HL, { DICT, fmt, store, escapeHtml, rel, toast, pick: fmt.pick, rand: fmt.rand, CTX })

  /** 前端构建版本（排查缓存问题时可在控制台核对） */
  const VERSION = 'v2.2'
  window.HL.VERSION = VERSION
  if (window.console && console.info) console.info('[HL] 前端版本', VERSION)

  /** 全局兜底：未捕获的脚本错误以提示条呈现，避免"点了没反应"无迹可查 */
  window.addEventListener('error', function (e) {
    try {
      toast('页面脚本错误：' + (e.message || '未知错误') + '（请按 Ctrl+F5 强制刷新）', 'danger', 6000)
    } catch (ignored) { /* 忽略 */ }
  })
  window.addEventListener('unhandledrejection', function (e) {
    try {
      const r = e.reason || {}
      toast('操作失败：' + (r.message || '请求异常') + '（请按 Ctrl+F5 强制刷新）', 'danger', 6000)
    } catch (ignored) { /* 忽略 */ }
  })`)
    writeFileSync(f, s, 'utf8')
    console.log('utils.js: 已加入版本号与全局错误提示')
  }
}

// 2) 所有页面：给本地 JS/CSS 引用加版本参数，规避浏览器缓存
function collect(dir, out = []) {
  for (const n of readdirSync(dir)) {
    const full = join(dir, n)
    if (statSync(full).isDirectory()) { if (n !== 'vendor' && n !== 'upload') collect(full, out) }
    else if (n.endsWith('.html')) out.push(full)
  }
  return out
}
let changed = 0
for (const file of collect(webapp)) {
  let html = readFileSync(file, 'utf8')
  const before = html
  html = html.replace(/(src|href)="([^"]*assets\/(?:js|css)\/[^"?]+\.(?:js|css))"/g, (m, attr, path) => `${attr}="${path}?${V}"`)
  if (html !== before) { writeFileSync(file, html, 'utf8'); changed++ }
}
console.log(`页面缓存参数已更新：${changed} 个`)