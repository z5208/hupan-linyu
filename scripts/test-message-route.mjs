/**
 * 消息跳转测试：验证顶栏消息中心的消息项链接指向正确页面，并带业务参数。
 * 前置：Tomcat 已启动 + MySQL 已导入数据。
 * 用法：node scripts/test-message-route.mjs
 */
import { JSDOM, VirtualConsole } from 'jsdom'
import { CookieJar } from 'tough-cookie'

const BASE = process.env.HL_BASE || 'http://localhost:8091/hupan-linyu'
const ACCOUNTS = {
  logistics: { username: 'hqadmin', password: '123456', id: 2, name: '王芳', role: 'logistics', page: 'admin/orders.html' },
  worker: { username: 'worker1', password: '123456', id: 3, name: '张建国', role: 'worker', page: 'worker/tasks.html' },
  owner: { username: 'owner1', password: '123456', id: 6, name: '李明', role: 'owner', page: 'owner/my-repairs.html' }
}

let pass = 0
let fail = 0
function check(name, cond, extra) {
  if (cond) { pass++; console.log(`[PASS] ${name}`) }
  else { fail++; console.log(`[FAIL] ${name}${extra ? ' | ' + extra : ''}`) }
}

async function loginOnce(acc) {
  const capRes = await fetch(`${BASE}/api/auth/captcha`)
  const capJson = await capRes.json()
  const m = /(\d+)\s*\+\s*(\d+)/.exec(capJson.data.question)
  const answer = m ? String(Number(m[1]) + Number(m[2])) : ''
  const c0 = (capRes.headers.getSetCookie ? capRes.headers.getSetCookie() : [])
    .map((c) => (/(JSESSIONID=[^;]+)/.exec(c || '') || [])[1]).filter(Boolean)[0]
  const res = await fetch(`${BASE}/api/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Cookie: c0 || '' },
    body: JSON.stringify({ username: acc.username, password: acc.password, captcha: answer })
  })
  const body = await res.json()
  if (!body || body.code !== 0) throw new Error('登录失败: ' + acc.username + ' ' + (body && body.msg))
  const map = {}
  for (const c of (res.headers.getSetCookie ? res.headers.getSetCookie() : []).concat(c0 ? [c0] : [])) {
    const one = /(?:JSESSIONID|HL_CSRF)=[^;]+/.exec(c || '')
    if (one) map[one[0].split('=')[0]] = one[0]
  }
  return { cookie: Object.values(map).join('; '), body }
}

async function openWithBell(acc) {
  const { cookie } = await loginOnce(acc)
  const html = await (await fetch(`${BASE}/${acc.page}`, { headers: { Cookie: cookie } })).text()
  const jar = new CookieJar()
  const path = new URL(BASE).pathname || '/'
  for (const one of cookie.split('; ')) {
    await jar.setCookie(`${one}; Path=${path}`, `http://localhost:${new URL(BASE).port}`)
  }
  const vc = new VirtualConsole()
  const errors = []
  vc.on('jsdomError', (e) => errors.push(String((e && e.message) || e).slice(0, 200)))
  vc.on('error', (m) => errors.push(String(m).slice(0, 200)))
  vc.on('warn', () => {})
  vc.on('log', () => {})
  const dom = await new Promise((resolve) => {
    const d = new JSDOM(html, {
      url: `${BASE}/${acc.page}`,
      runScripts: 'dangerously',
      resources: 'usable',
      pretendToBeVisual: true,
      virtualConsole: vc,
      cookieJar: jar,
      beforeParse(w) {
        w.localStorage.setItem('hly_token', JSON.stringify('sess_' + acc.id))
        w.localStorage.setItem('hly_user', JSON.stringify({ id: acc.id, username: acc.username, name: acc.name, role: acc.role }))
      }
    })
    d.window.addEventListener('load', () => resolve(d))
    setTimeout(() => resolve(d), 12000)
  })
  await new Promise((r) => setTimeout(r, 800))
  // 打开铃铛下拉，触发消息列表加载
  const bell = dom.window.document.getElementById('hl-msg-bell')
  if (bell) bell.click()
  await new Promise((r) => setTimeout(r, 1800))
  const items = [...dom.window.document.querySelectorAll('.hl-msg-item')]
  const hrefs = items.map((a) => a.getAttribute('href'))
  dom.window.close()
  return { hrefs, errors }
}

async function main() {
  // 后勤：应出现跳转到 admin/orders.html?orderId= 或 evaluations 的消息
  const hq = await openWithBell(ACCOUNTS.logistics)
  check('后勤·消息项已渲染', hq.hrefs.length >= 1, 'count=' + hq.hrefs.length)
  check('后勤·工单类消息跳转到工单页并带 orderId',
    hq.hrefs.some((h) => /admin\/orders\.html\?orderId=\d+/.test(h)),
    hq.hrefs.join(' | '))
  check('后勤·评价类消息跳转到评价页并带 evaluationId',
    hq.hrefs.some((h) => /admin\/evaluations\.html\?evaluationId=\d+/.test(h)),
    hq.hrefs.join(' | '))

  // 维修人员
  const wk = await openWithBell(ACCOUNTS.worker)
  check('维修人员·消息跳转到任务页并带 orderId',
    wk.hrefs.some((h) => /worker\/tasks\.html\?orderId=\d+/.test(h)),
    wk.hrefs.join(' | '))

  // 业主
  const ow = await openWithBell(ACCOUNTS.owner)
  check('业主·消息跳转到我的报修并带 orderId',
    ow.hrefs.some((h) => /owner\/my-repairs\.html\?orderId=\d+/.test(h)),
    ow.hrefs.join(' | '))

  // 目标页自动展开：直接请求带参页面，断言页面含自动展开逻辑
  const probe = await fetch(`${BASE}/admin/orders.html?orderId=1`, {
    headers: { Cookie: (await loginOnce(ACCOUNTS.logistics)).cookie }
  }).then((r) => r.text())
  check('工单页包含 ?orderId 自动展开逻辑', probe.includes('__autoOrderId'))
  const probe2 = await fetch(`${BASE}/admin/evaluations.html?evaluationId=1`, {
    headers: { Cookie: (await loginOnce(ACCOUNTS.logistics)).cookie }
  }).then((r) => r.text())
  check('评价页包含 ?evaluationId 自动展开逻辑', probe2.includes('__autoEvalId'))

  console.log(`\n== 消息跳转测试：${pass} 通过 / ${fail} 失败 ==`)
  if (fail) process.exit(1)
}

main().catch((e) => {
  console.error('执行异常:', e)
  process.exit(1)
})