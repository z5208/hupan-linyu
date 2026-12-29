/**
 * 前端脚本合并（构建期）：
 * 1) 按依赖顺序把 utils / mock / api / components 合并为 assets/js/app.bundle.js；
 * 2) 把 18 个页面中分散的 12+ 个 <script src="assets/js/..."> 标签替换为单个 bundle 引用。
 * 说明：源文件仍按域拆分便于维护；修改 JS 后需重新执行本脚本。
 * 用法：node scripts/build-bundle.mjs
 */
import { readFileSync, writeFileSync, readdirSync, statSync } from 'node:fs'
import { createHash } from 'node:crypto'
import { resolve, dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const webapp = resolve(root, 'src', 'main', 'webapp')

/** 合并顺序（必须先 utils，mock 先于 api，http 先于其它 api） */
const BUNDLE_FILES = [
  'assets/js/utils.js',
  'assets/js/mock/seed.js',
  'assets/js/mock/db.js',
  'assets/js/api/http.js',
  'assets/js/api/auth.js',
  'assets/js/api/public.js',
  'assets/js/api/order.js',
  'assets/js/api/worker.js',
  'assets/js/api/warehouse.js',
  'assets/js/api/archive.js',
  'assets/js/api/evaluation.js',
  'assets/js/api/schedule.js',
  'assets/js/api/priority.js',
  'assets/js/api/user.js',
  'assets/js/api/dashboard.js',
  'assets/js/api/message.js',
  'assets/js/api/dict.js',
  'assets/js/api/upload.js',
  'assets/js/api/facility.js',
  'assets/js/api/security.js',
  'assets/js/api/vehicle.js',
  'assets/js/api/greening.js',
  'assets/js/api/owner-archive.js',
  'assets/js/api/staff.js',
  'assets/js/api/community.js',
  'assets/js/api/billing.js',
  'assets/js/api/renovation.js',
  'assets/js/api/vote.js',
  'assets/js/site-map.js',
  'assets/js/components/tags.js'
]

// 1) 生成 bundle
let bundle = '/*! 自动生成：由 scripts/build-bundle.mjs 合并 utils/mock/api/components，请勿手工修改 */\n'
for (const rel of BUNDLE_FILES) {
  const code = readFileSync(resolve(webapp, rel), 'utf8')
  bundle += `;\n/* ---------- ${rel} ---------- */\n${code}\n`
}
writeFileSync(resolve(webapp, 'assets/js/app.bundle.js'), bundle, 'utf8')
const CONTENT_HASH = createHash('sha1').update(bundle).digest('hex').slice(0, 6) + '-' + Date.now().toString(36)
console.log(`✅ app.bundle.js 已生成（${BUNDLE_FILES.length} 个源文件，${(bundle.length / 1024).toFixed(1)} KB，版本 ${CONTENT_HASH}）`)

// 1.5) 把所有页面本地 js/css 的 ?v= 更新为内容哈希（保证每次构建都能击穿浏览器缓存）
function walk(dir, out = []) {
  for (const n of readdirSync(dir)) {
    const full = join(dir, n)
    if (statSync(full).isDirectory()) { if (n !== 'vendor' && n !== 'upload') walk(full, out) }
    else if (n.endsWith('.html')) out.push(full)
  }
  return out
}
let hashUpdated = 0
for (const file of walk(webapp)) {
  let html = readFileSync(file, 'utf8')
  const before = html
  html = html.replace(/(assets\/(?:js|css)\/[^"?]+\.(?:js|css))\?v=[^"]*/g, `$1?v=${CONTENT_HASH}`)
  html = html.replace(/(src|href)="([^"]*assets\/js\/app\.bundle\.js)"/g, `$1="$2?v=${CONTENT_HASH}"`)
  if (html !== before) { writeFileSync(file, html, 'utf8'); hashUpdated++ }
}
console.log(`✅ 已更新 ${hashUpdated} 个页面的资源版本号为 ${CONTENT_HASH}`)

// 2) 重写页面脚本引用
function collect(dir, out = []) {
  for (const name of readdirSync(dir)) {
    const full = join(dir, name)
    if (statSync(full).isDirectory()) {
      if (name === 'assets' || name === 'WEB-INF') continue
      collect(full, out)
    } else if (name.endsWith('.html')) {
      out.push(full)
    }
  }
  return out
}

const scriptRe = /[ \t]*<script src="([^"]*assets\/js\/(?:utils|mock\/[a-z]+|api\/[a-z]+|components\/[a-z]+)\.js)"><\/script>\r?\n?/g
let changed = 0
for (const file of collect(webapp)) {
  const html = readFileSync(file, 'utf8')
  const relPath = file.includes(webapp + '\\admin') || file.includes(webapp + '\\worker') || file.includes(webapp + '\\owner')
    ? '../assets/js/app.bundle.js'
    : 'assets/js/app.bundle.js'
  if (!/assets\/js\/utils\.js/.test(html)) {
    continue
  }
  let replaced = html.replace(scriptRe, '')
  // 在原来第一个脚本位置插入 bundle（放在 vendor 之后）
  const anchor = /([ \t]*<script src="[^"]*assets\/vendor\/bootstrap\/js\/bootstrap\.bundle\.min\.js"><\/script>\r?\n)/.exec(replaced)
  if (anchor) {
    replaced = replaced.replace(anchor[0], anchor[0] + `  <script src="${relPath}"></script>\n`)
  } else {
    replaced = replaced.replace('</body>', `  <script src="${relPath}"></script>\n</body>`)
  }
  if (replaced !== html) {
    writeFileSync(file, replaced, 'utf8')
    changed++
  }
}
console.log(`✅ 已更新 ${changed} 个页面的脚本引用`)
console.log('提示：页面仍保留 guard.js / layout-*.js 的独立引用（它们在 bundle 之后执行）')