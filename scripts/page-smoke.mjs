/**
 * 页面级冒烟（真实后端）：jsdom 加载页面 -> 执行前端脚本 -> 通过 XHR 调 Servlet -> 断言渲染结果。
 * 前置：Tomcat 已部署运行；MySQL 已导入数据。
 * 用法：node scripts/page-smoke.mjs
 */
import { JSDOM, VirtualConsole } from 'jsdom'
import { CookieJar } from 'tough-cookie'

const BASE = process.env.HL_BASE || 'http://localhost:8090/hupan-linyu'

const ACCOUNTS = {
  sysadmin: { username: 'admin', password: '123456', id: 1, name: '系统管理员', role: 'sysadmin' },
  logistics: { username: 'hqadmin', password: '123456', id: 2, name: '王芳', role: 'logistics' },
  worker: { username: 'worker1', password: '123456', id: 3, name: '张建国', role: 'worker' },
  owner: { username: 'owner1', password: '123456', id: 6, name: '李明', role: 'owner' },
  owner3: { username: 'owner3', password: '123456', id: 8, name: '陈静', role: 'owner' },
  dispatcher: { username: 'callcenter', password: '123456', id: 10, name: '小林（接线员）', role: 'dispatcher' },
  security: { username: 'security1', password: '123456', id: 28, name: '赵铁柱', role: 'security' },
  greening: { username: 'gardener1', password: '123456', id: 31, name: '李园', role: 'greening' },
  equipment: { username: 'equipment1', password: '123456', id: 33, name: '吴国庆', role: 'equipment' }
}

const PAGES = [
  { path: 'index.html', role: null, check: `document.querySelectorAll('#index-stats .stat-card').length >= 4 && document.querySelectorAll('#index-notices .hl-notice-card').length >= 1 && document.querySelectorAll('#hl-site-map .map-bld').length === 35` },
  { path: 'guide.html', role: null, check: `!!document.querySelector('#faq')` },
  { path: 'login.html', role: null, check: `document.querySelectorAll('#demo-accounts button').length >= 5` },
  { path: 'register.html', role: null, check: `document.querySelectorAll('#building option').length >= 8` },
  { path: 'owner/my-repairs.html', role: 'owner', check: `document.querySelectorAll('#mine-stats .stat-card').length >= 4 && document.querySelectorAll('#mine-list table tbody tr').length >= 1` },
  { path: 'admin/orders.html', role: 'logistics', check: `document.querySelectorAll('#order-list table tbody tr').length >= 1 && document.querySelectorAll('#order-stats .stat-card').length >= 4` },
  { path: 'admin/warehouse.html', role: 'logistics', check: `document.querySelectorAll('#item-list table tbody tr').length >= 1` },
  { path: 'admin/inventory.html', role: 'logistics', check: `document.querySelectorAll('#inv-list table tbody tr').length >= 1 && document.querySelectorAll('#warn-list .hl-notice-card').length >= 1` },
  { path: 'admin/archive.html', role: 'logistics', check: `document.querySelectorAll('#archive-list .hl-notice-card').length >= 1` },
  { path: 'admin/priority.html', role: 'logistics', check: `document.querySelectorAll('#level-list table tbody tr').length >= 3` },
  { path: 'admin/evaluations.html', role: 'logistics', check: `document.querySelectorAll('#eval-stats .stat-card').length >= 4 && document.querySelectorAll('#eval-list table tbody tr').length >= 1` },
  { path: 'admin/schedule.html', role: 'logistics', check: `document.querySelectorAll('#month-view .hl-cal-cell').length === 42 && document.querySelectorAll('#detail-list table tbody tr').length >= 1 && !!document.getElementById('autoModal') && !document.getElementById('week-grid')` },
  { path: 'admin/users.html', role: 'sysadmin', check: `document.querySelectorAll('#user-list table tbody tr').length >= 8 && document.querySelectorAll('#building-list table tbody tr').length >= 8` },
  { path: 'admin/dashboard.html', role: 'logistics', echartsStub: true, check: `document.querySelectorAll('#dash-stats .stat-card').length >= 4` },
  { path: 'worker/tasks.html', role: 'worker', check: `document.querySelectorAll('#task-list table tbody tr').length >= 1` },
  { path: 'worker/my-schedule.html', role: 'worker', check: `document.querySelectorAll('#my-schedule-list table tbody tr').length >= 1` },
  { path: 'dispatcher/workbench.html', role: 'dispatcher', check: `document.querySelectorAll('#ow-type option').length >= 5 && document.querySelectorAll('#pending-list table tbody tr').length >= 1` },
  // ---------- v5 新页面 ----------
  { path: 'admin/equipment.html', role: 'logistics', check: `document.querySelectorAll('#eq-stats .stat-card').length >= 4 && document.querySelectorAll('#eq-list table tbody tr').length >= 20` },
  { path: 'admin/inspection.html', role: 'logistics', check: `document.querySelectorAll('#insp-stats .stat-card').length >= 3 && document.querySelectorAll('#plan-list table tbody tr').length >= 10 && document.querySelectorAll('#rec-list table tbody tr').length >= 1` },
  { path: 'admin/fire.html', role: 'logistics', check: `document.querySelectorAll('#fire-stats .stat-card').length >= 4 && document.querySelectorAll('#fire-list table tbody tr').length >= 10` },
  { path: 'admin/maintenance.html', role: 'logistics', check: `document.querySelectorAll('#mo-stats .stat-card').length >= 3 && document.querySelectorAll('#mo-list table tbody tr').length >= 5` },
  { path: 'admin/security.html', role: 'logistics', check: `document.querySelectorAll('#sec-stats .stat-card').length >= 6 && document.querySelectorAll('#shift-grid table tbody tr').length >= 5 && !!document.getElementById('tab-pshift') && !!document.getElementById('btn-add-pshift')` },
  { path: 'admin/vehicles.html', role: 'logistics', check: `document.querySelectorAll('#vehicle-stats .stat-card').length >= 8 && document.querySelectorAll('#space-list table tbody tr').length >= 10` },
  { path: 'admin/greening.html', role: 'logistics', check: `document.querySelectorAll('#green-stats .stat-card').length >= 4 && document.querySelectorAll('#area-list table tbody tr').length >= 5 && document.querySelectorAll('#task-list table tbody tr').length >= 5` },
  { path: 'admin/owners.html', role: 'logistics', check: `document.querySelectorAll('#owner-stats .stat-card').length >= 4 && document.querySelectorAll('#owner-list table tbody tr').length >= 5` },
  { path: 'admin/staff.html', role: 'logistics', check: `document.querySelectorAll('#staff-stats .stat-card').length >= 4 && document.querySelectorAll('#staff-list table tbody tr').length >= 10` },
  { path: 'worker/inspection.html', role: 'worker', check: `document.querySelectorAll('#my-stats .stat-card').length >= 3 && document.querySelectorAll('#my-plans .hl-card').length >= 1 && document.querySelectorAll('#my-records table tbody tr').length >= 1` },
  { path: 'gardener/tasks.html', role: 'greening', check: `document.querySelectorAll('#gt-stats .stat-card').length >= 3 && document.querySelectorAll('#gt-task-list .gt-task-card').length >= 1` },
  { path: 'security/workbench.html', role: 'security', check: `document.querySelectorAll('#wb-stats .stat-card').length >= 4 && document.getElementById('wb-visitors').textContent.trim().length > 10 && document.getElementById('wb-events').textContent.trim().length > 5 && document.getElementById('wb-patrol-assign').textContent.trim().length > 5` },
  { path: 'owner/profile.html', role: 'owner', check: `document.querySelectorAll('#op-info .op-info-item').length >= 4 && document.getElementById('op-vehicles').textContent.trim().length > 5` },
  { path: 'admin/equipment.html', role: 'equipment', check: `document.querySelectorAll('#eq-stats .stat-card').length >= 4 && document.querySelectorAll('#eq-list table tbody tr').length >= 20` },
  { path: 'admin/equipment.html', role: 'dispatcher', check: `document.querySelectorAll('#eq-stats .stat-card').length === 0` },
  // ---------- v9 新页面 ----------
  { path: 'admin/community.html', role: 'logistics', check: `document.querySelectorAll('#cm-stats .stat-card').length >= 8 && document.querySelectorAll('#building-grid .cm-bcard').length === 35 && document.querySelectorAll('#cm-todo .cm-todo').length >= 6` },
  { path: 'admin/billing.html', role: 'logistics', check: `document.querySelectorAll('#bill-stats .stat-card').length >= 4 && document.querySelectorAll('#bill-list table tbody tr').length >= 5` },
  { path: 'owner/billing.html', role: 'owner', check: `document.querySelectorAll('#ob-stats .stat-card').length >= 4 && document.querySelectorAll('#ob-list table tbody tr').length >= 1` },
  { path: 'admin/renovation.html', role: 'logistics', check: `document.querySelectorAll('#reno-stats .stat-card').length >= 5 && document.querySelectorAll('#reno-list table tbody tr').length >= 10` },
  { path: 'owner/renovation.html', role: 'owner3', check: `document.querySelectorAll('#own-stats .stat-card').length >= 5 && document.querySelectorAll('#own-list .reno-own-item').length >= 1` },
  { path: 'admin/votes.html', role: 'logistics', check: `document.querySelectorAll('#vote-stats .stat-card').length >= 4 && document.querySelectorAll('#vote-list .vote-card').length === 4` },
  { path: 'owner/votes.html', role: 'owner', check: `document.querySelectorAll('#vote-list .vote-card').length === 4 && document.getElementById('owner-summary').textContent.trim().length > 0` }
]

const IGNORED = [/Not implemented: navigation/i, /Could not parse CSS/i, /getContext/i, /canvas/i, /ECHARTS/i]

// 页面内的未处理 Promise 拒绝不应中断整轮冒烟（记录后继续）
const unhandled = []
process.on('unhandledRejection', (e) => {
  unhandled.push(String((e && e.message) || e).slice(0, 200))
})

async function loginOnce(account) {
  // 1) 取验证码（同一会话）
  const capRes = await fetch(`${BASE}/api/auth/captcha`)
  const capJson = await capRes.json()
  const q = (capJson.data && capJson.data.question) || ''
  const m = /(\d+)\s*\+\s*(\d+)/.exec(q)
  const answer = m ? String(Number(m[1]) + Number(m[2])) : ''
  const cookies0 = capRes.headers.getSetCookie ? capRes.headers.getSetCookie() : []
  const jsession0 = cookies0.map((c) => (/(JSESSIONID=[^;]+)/.exec(c || '') || [])[1]).filter(Boolean)[0]

  // 2) 登录（带会话与验证码）
  const res = await fetch(`${BASE}/api/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Cookie: jsession0 || '' },
    body: JSON.stringify({ username: account.username, password: account.password, captcha: answer })
  })
  const body = await res.json()
  if (!body || body.code !== 0) throw new Error('登录失败: ' + account.username + ' ' + (body && body.msg))
  const sc = res.headers.getSetCookie ? res.headers.getSetCookie() : [res.headers.get('set-cookie')]
  // 合并验证码请求与登录响应下发的 Cookie（登录响应可能不重复下发 JSESSIONID）
  const map = {}
  for (const c of sc.concat(cookies0)) {
    const one = /(?:JSESSIONID|HL_CSRF)=[^;]+/.exec(c || '')
    if (one) map[one[0].split('=')[0]] = one[0]
  }
  const cookieStr = Object.values(map).join('; ')
  if (!/JSESSIONID=/.test(cookieStr)) throw new Error('登录未返回 JSESSIONID: ' + account.username)
  return cookieStr
}

async function loadPage(page, jsession) {
  const virtualConsole = new VirtualConsole()
  const errors = []
  virtualConsole.on('jsdomError', (e) => errors.push(String((e && e.message) || e).slice(0, 300)))
  virtualConsole.on('error', (m) => errors.push(String(m).slice(0, 300)))
  virtualConsole.on('warn', () => {})
  virtualConsole.on('log', () => {})

  // 抓取页面 HTML 必须携带会话 Cookie，否则受保护页面会被 Filter 重定向到登录页
  const res = await fetch(`${BASE}/${page.path}`, {
    headers: jsession ? { Cookie: jsession } : {},
    redirect: 'follow'
  })
  let html = await res.text()
  if (!res.ok || /<title>[^<]*登录/.test(html) && page.role) {
    throw new Error(`页面抓取异常 status=${res.status} url=${res.url}`)
  }
  if (page.echartsStub) {
    html = html.replace(/<script[^>]*echarts[^>]*><\/script>/i, '')
  }

  const jar = new CookieJar()
  if (jsession) {
    const cookiePath = new URL(BASE).pathname || '/'
    for (const one of jsession.split('; ')) {
      await jar.setCookie(`${one}; Path=${cookiePath}`, `http://localhost:${new URL(BASE).port || 80}`)
    }
  }

  const dom = await new Promise((resolve) => {
    const jsdom = new JSDOM(html, {
      url: `${BASE}/${page.path}`,
      runScripts: 'dangerously',
      resources: 'usable',
      pretendToBeVisual: true,
      virtualConsole,
      cookieJar: jar,
      beforeParse(window) {
        if (page.echartsStub) {
          window.echarts = { init: () => ({ setOption() {}, resize() {}, dispose() {} }) }
        }
        if (page.role) {
          const acc = ACCOUNTS[page.role]
          window.localStorage.setItem('hly_token', JSON.stringify('sess_' + acc.id + '_smoke'))
          window.localStorage.setItem('hly_user', JSON.stringify(acc))
        }
      }
    })
    jsdom.window.addEventListener('load', () => resolve(jsdom))
    setTimeout(() => resolve(jsdom), 12000)
  })

  await new Promise((r) => setTimeout(r, 1800))

  let ok = false
  let checkMsg = ''
  try {
    ok = dom.window.eval(`(${page.check})`)
  } catch (e) {
    checkMsg = String((e && e.message) || e).slice(0, 200)
  }
  const real = [...new Set(errors.filter((m) => !IGNORED.some((re) => re.test(m))))]
  dom.window.close()
  return { ok, checkMsg, errors: real }
}

async function main() {
  // 预登录四种角色（复用会话）
  const sessions = {}
  for (const [role, acc] of Object.entries(ACCOUNTS)) {
    sessions[role] = await loginOnce(acc)
  }

  let fail = 0
  for (const page of PAGES) {
    try {
      const r = await loadPage(page, page.role ? sessions[page.role] : null)
      if (r.ok && r.errors.length === 0) {
        console.log(`[PASS] ${page.path}`)
      } else {
        fail++
        console.log(`[FAIL] ${page.path}${r.checkMsg ? ' | 断言异常: ' + r.checkMsg : ''}${r.errors.length ? ' | 错误: ' + r.errors.join(' ;; ') : ''}`)
      }
    } catch (e) {
      fail++
      console.log(`[FAIL] ${page.path} | 加载异常: ${String((e && e.message) || e).slice(0, 200)}`)
    }
  }
  console.log(`\n== 页面冒烟（真实后端）：${PAGES.length - fail}/${PAGES.length} 通过 ==`)
  process.exit(fail ? 1 : 0)
}

main().catch((e) => {
  console.error('执行异常:', e)
  process.exit(1)
})