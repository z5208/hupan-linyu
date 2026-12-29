import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const oldLine = "  const sc = res.headers.getSetCookie ? res.headers.getSetCookie() : [res.headers.get('set-cookie')]\n  const all = sc.map((c) => (/(?:JSESSIONID|HL_CSRF)=[^;]+/.exec(c || '') || [])[0]).filter(Boolean)\n  const cookieStr = all.join('; ')"
const newLine = "  const sc = res.headers.getSetCookie ? res.headers.getSetCookie() : [res.headers.get('set-cookie')]\n  // 合并验证码请求与登录响应下发的 Cookie（登录响应可能不重复下发 JSESSIONID）\n  const map = {}\n  for (const c of sc.concat(cookies0)) {\n    const one = /(?:JSESSIONID|HL_CSRF)=[^;]+/.exec(c || '')\n    if (one) map[one[0].split('=')[0]] = one[0]\n  }\n  const cookieStr = Object.values(map).join('; ')"
for (const f of ['scripts/page-smoke.mjs', 'scripts/button-smoke.mjs']) {
  const p = resolve(root, f)
  let s = readFileSync(p, 'utf8')
  if (s.includes(oldLine)) { s = s.split(oldLine).join(newLine); writeFileSync(p, s, 'utf8'); console.log(f + ': 已修正 Cookie 合并') }
  else { console.log(f + ': 未匹配（检查结构）') }
}