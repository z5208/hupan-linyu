/** 更新页面/按钮冒烟脚本：适配验证码登录与 CSRF Cookie。用法：node scripts/patch-smoke-login.mjs */
import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')

const NEW_LOGIN = `async function loginOnce(account) {
  // 1) 取验证码（同一会话）
  const capRes = await fetch(\`\${BASE}/api/auth/captcha\`)
  const capJson = await capRes.json()
  const q = (capJson.data && capJson.data.question) || ''
  const m = /(\\d+)\\s*\\+\\s*(\\d+)/.exec(q)
  const answer = m ? String(Number(m[1]) + Number(m[2])) : ''
  const cookies0 = capRes.headers.getSetCookie ? capRes.headers.getSetCookie() : []
  const jsession0 = cookies0.map((c) => (/(JSESSIONID=[^;]+)/.exec(c || '') || [])[1]).filter(Boolean)[0]

  // 2) 登录（带会话与验证码）
  const res = await fetch(\`\${BASE}/api/auth/login\`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Cookie: jsession0 || '' },
    body: JSON.stringify({ username: account.username, password: account.password, captcha: answer })
  })
  const body = await res.json()
  if (!body || body.code !== 0) throw new Error('登录失败: ' + account.username + ' ' + (body && body.msg))
  const sc = res.headers.getSetCookie ? res.headers.getSetCookie() : [res.headers.get('set-cookie')]
  const all = sc.map((c) => (/(?:JSESSIONID|HL_CSRF)=[^;]+/.exec(c || '') || [])[0]).filter(Boolean)
  const cookieStr = all.join('; ')
  if (!/JSESSIONID=/.test(cookieStr)) throw new Error('登录未返回 JSESSIONID: ' + account.username)
  return cookieStr
}`

function patch(file, replacements) {
  let s = readFileSync(resolve(root, file), 'utf8')
  let changed = 0
  for (const [from, to] of replacements) {
    if (s.includes(from)) { s = s.split(from).join(to); changed++ }
  }
  writeFileSync(resolve(root, file), s, 'utf8')
  console.log(`${file}: 替换 ${changed}/${replacements.length}`)
}

const OLD_LOGIN_A = `async function loginOnce(account) {
  const res = await fetch(\`\${BASE}/api/auth/login\`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: account.username, password: account.password })
  })
  const sc = res.headers.getSetCookie ? res.headers.getSetCookie() : [res.headers.get('set-cookie')]
  const jsession = sc.map((c) => (/(JSESSIONID=[^;]+)/.exec(c || '') || [])[1]).filter(Boolean)[0]
  if (!jsession) throw new Error('登录未返回 JSESSIONID: ' + account.username)
  return jsession
}`

const OLD_LOGIN_B = `async function loginOnce(acc) {
  const res = await fetch(\`\${BASE}/api/auth/login\`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: acc.username, password: acc.password })
  })
  const sc = res.headers.getSetCookie ? res.headers.getSetCookie() : [res.headers.get('set-cookie')]
  const j = sc.map((c) => (/(JSESSIONID=[^;]+)/.exec(c || '') || [])[1]).filter(Boolean)[0]
  if (!j) throw new Error('登录失败: ' + acc.username)
  return j
}`

// page-smoke.mjs
patch('scripts/page-smoke.mjs', [
  [OLD_LOGIN_A, NEW_LOGIN],
  [`const jar = new CookieJar()
  if (jsession) {
    // Cookie 作用路径需与部署上下文一致（如 /hupan-linyu 或 /hupan_linyu_war）
    const cookiePath = new URL(BASE).pathname || '/'
    await jar.setCookie(\`\${jsession}; Path=\${cookiePath}\`, \`http://localhost:\${new URL(BASE).port || 80}\`)
  }`,
   `const jar = new CookieJar()
  if (jsession) {
    const cookiePath = new URL(BASE).pathname || '/'
    for (const one of jsession.split('; ')) {
      await jar.setCookie(\`\${one}; Path=\${cookiePath}\`, \`http://localhost:\${new URL(BASE).port || 80}\`)
    }
  }`]
])

// button-smoke.mjs
patch('scripts/button-smoke.mjs', [
  [OLD_LOGIN_B, NEW_LOGIN],
  [`const jar = new CookieJar()
  const cookiePath = new URL(BASE).pathname || '/'
  if (jsession) await jar.setCookie(\`\${jsession}; Path=\${cookiePath}\`, \`http://localhost:\${new URL(BASE).port || 80}\`)`,
   `const jar = new CookieJar()
  const cookiePath = new URL(BASE).pathname || '/'
  if (jsession) {
    for (const one of jsession.split('; ')) {
      await jar.setCookie(\`\${one}; Path=\${cookiePath}\`, \`http://localhost:\${new URL(BASE).port || 80}\`)
    }
  }`]
])
console.log('完成')