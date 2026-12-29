/**
 * 按钮交互冒烟：jsdom 加载页面并模拟点击关键按钮，断言弹窗打开 / 表单被填充 / 无 JS 错误。
 * 覆盖此前“点击无响应”的高风险按钮（编辑、派单、入库、盘点、调班、新增、回访、完成维修等）。
 * 前置：Tomcat 已部署运行 + MySQL 已导入数据。
 * 用法：node scripts/button-smoke.mjs
 */
import { JSDOM, VirtualConsole } from 'jsdom'
import { CookieJar } from 'tough-cookie'

const BASE = process.env.HL_BASE || 'http://localhost:8091/hupan-linyu'

const ACCOUNTS = {
  sysadmin: { username: 'admin', password: '123456', id: 1, name: '系统管理员', role: 'sysadmin' },
  logistics: { username: 'hqadmin', password: '123456', id: 2, name: '王芳', role: 'logistics' },
  worker: { username: 'worker1', password: '123456', id: 3, name: '张建国', role: 'worker' },
  owner: { username: 'owner1', password: '123456', id: 6, name: '李明', role: 'owner' },
  dispatcher: { username: 'callcenter', password: '123456', id: 10, name: '小林（接线员）', role: 'dispatcher' },
  security: { username: 'security1', password: '123456', id: 28, name: '赵铁柱', role: 'security' },
  greening: { username: 'gardener1', password: '123456', id: 31, name: '李园', role: 'greening' },
  equipment: { username: 'equipment1', password: '123456', id: 33, name: '吴国庆', role: 'equipment' }
}

const IGNORED = [/Not implemented: navigation/i, /Could not parse CSS/i, /getContext/i, /canvas/i, /ECHARTS/i]

const unhandled = []
process.on('unhandledRejection', (e) => unhandled.push(String((e && e.message) || e).slice(0, 200)))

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

/** 载入页面 */
async function openPage(path, role, jsession, { echartsStub = false } = {}) {
  const vc = new VirtualConsole()
  const errors = []
  vc.on('jsdomError', (e) => errors.push(String((e && e.message) || e).slice(0, 300)))
  vc.on('error', (m) => errors.push(String(m).slice(0, 300)))
  vc.on('warn', () => {})
  vc.on('log', () => {})

  const res = await fetch(`${BASE}/${path}`, { headers: jsession ? { Cookie: jsession } : {} })
  let html = await res.text()
  if (echartsStub) html = html.replace(/<script[^>]*echarts[^>]*><\/script>/i, '')

  const jar = new CookieJar()
  const cookiePath = new URL(BASE).pathname || '/'
  if (jsession) {
    for (const one of jsession.split('; ')) {
      await jar.setCookie(`${one}; Path=${cookiePath}`, `http://localhost:${new URL(BASE).port || 80}`)
    }
  }

  const dom = await new Promise((resolve) => {
    const d = new JSDOM(html, {
      url: `${BASE}/${path}`,
      runScripts: 'dangerously',
      resources: 'usable',
      pretendToBeVisual: true,
      virtualConsole: vc,
      cookieJar: jar,
      beforeParse(w) {
        if (echartsStub) w.echarts = { init: () => ({ setOption() {}, resize() {}, dispose() {} }) }
        const acc = ACCOUNTS[role]
        w.localStorage.setItem('hly_token', JSON.stringify('sess_' + acc.id + '_btn'))
        w.localStorage.setItem('hly_user', JSON.stringify(acc))
        w.confirm = () => true
      }
    })
    d.window.addEventListener('load', () => resolve(d))
    setTimeout(() => resolve(d), 12000)
  })
  await new Promise((r) => setTimeout(r, 1600))
  return { dom, win: dom.window, doc: dom.window.document, errors }
}

const modalShown = (doc, id) => {
  const el = doc.getElementById(id)
  return !!(el && el.classList.contains('show'))
}

async function waitFor(fn, ms = 2500) {
  const start = Date.now()
  while (Date.now() - start < ms) {
    if (fn()) return true
    await new Promise((r) => setTimeout(r, 120))
  }
  return false
}

const results = []
function record(name, ok, detail) {
  results.push({ name, ok, detail })
  console.log(`${ok ? '[PASS]' : '[FAIL]'} ${name}${ok || !detail ? '' : ' | ' + detail}`)
}

async function main() {
  const sessions = {}
  for (const [role, acc] of Object.entries(ACCOUNTS)) sessions[role] = await loginOnce(acc)

  // ---------- 1. 仓库管理：编辑 / 进货入库 / 新增物资 ----------
  {
    const { win, doc, errors } = await openPage('admin/warehouse.html', 'logistics', sessions.logistics)
    const editBtn = doc.querySelector('[data-edit]')
    editBtn && editBtn.click()
    const opened = await waitFor(() => modalShown(doc, 'itemModal'))
    const nameFilled = doc.getElementById('im-name') && doc.getElementById('im-name').value.length > 0
    record('仓库·编辑物资按钮打开弹窗并回填名称', opened && nameFilled, `opened=${opened} name=${doc.getElementById('im-name') && doc.getElementById('im-name').value}`)
    record('仓库·编辑物资无 JS 错误', errors.length === 0, errors.join(' ;; '))

    const addBtn = doc.querySelector('[data-bs-target="#itemModal"]')
    // 关闭当前弹窗后再点新增（避免遮挡）
    addBtn && addBtn.click()
    await new Promise((r) => setTimeout(r, 400))
    record('仓库·新增物资按钮清空表单', doc.getElementById('im-id').value === '' && doc.getElementById('im-title').textContent.includes('新增'))

    const stockBtn = doc.querySelector('[data-stockin]')
    stockBtn && stockBtn.click()
    const sOpened = await waitFor(() => modalShown(doc, 'stockInModal'))
    record('仓库·进货入库按钮打开弹窗', sOpened && doc.getElementById('si-info').textContent.length > 0)
    win.close()
  }

  // ---------- 2. 库存管理：入库/出库/盘点/预警补货 ----------
  {
    const { win, doc, errors } = await openPage('admin/inventory.html', 'logistics', sessions.logistics)
    const inBtn = doc.querySelector('[data-in]')
    inBtn && inBtn.click()
    record('库存·入库按钮打开弹窗并填充物资下拉', await waitFor(() => modalShown(doc, 'irModal') && doc.querySelectorAll('#ir-item option').length > 0))
    const outBtn = doc.querySelector('[data-out]')
    outBtn && outBtn.click()
    await new Promise((r) => setTimeout(r, 600))
    record('库存·出库按钮显示关联工单输入', doc.getElementById('ir-order').style.display !== 'none')
    const ckBtn = doc.querySelector('[data-check]')
    ckBtn && ckBtn.click()
    record('库存·盘点按钮打开弹窗并回填账面库存', await waitFor(() => modalShown(doc, 'checkModal') && doc.getElementById('ck-stock').value !== ''))
    record('库存·按钮操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 3. 报修工单：派单弹窗（人员来自后端） ----------
  {
    const { win, doc, errors } = await openPage('admin/orders.html', 'logistics', sessions.logistics)
    const dispatchBtn = doc.querySelector('[data-dispatch]') || doc.querySelector('[data-accept]')
    if (dispatchBtn) {
      dispatchBtn.click()
      await new Promise((r) => setTimeout(r, 1200))
      const hasModal = modalShown(doc, 'dispatchModal') || modalShown(doc, 'detailModal')
      record('工单·操作按钮有响应', hasModal, dispatchBtn.textContent.trim())
    } else {
      // 前置测试可能已把待处理工单全部派完，此时跳过（不算失败）
      record('工单·操作按钮（当前无待处理工单，跳过）', true)
    }
    // 自动派单按钮存在性（有待处理单时必须可用）
    const autoBtn = doc.querySelector('[data-autodispatch]')
    record('工单·自动派单按钮渲染', !autoBtn || autoBtn.textContent.includes('自动派单'))
    record('工单·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 4. 优先级：编辑等级 / 新增等级 ----------
  {
    const { win, doc, errors } = await openPage('admin/priority.html', 'logistics', sessions.logistics)
    const editBtn = doc.querySelector('[data-edit]')
    editBtn && editBtn.click()
    const opened = await waitFor(() => modalShown(doc, 'levelModal'))
    const filled = doc.getElementById('lm-label').value.length > 0
    record('优先级·编辑等级打开弹窗并回填', opened && filled, `opened=${opened} label=${doc.getElementById('lm-label').value}`)
    const addBtn = doc.querySelector('[data-bs-target="#levelModal"]')
    addBtn && addBtn.click()
    await new Promise((r) => setTimeout(r, 400))
    record('优先级·新增等级清空表单', doc.getElementById('lm-key').value === '')
    record('优先级·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 5. 排班：新增 / 调班 / 临时加派 ----------
  {
    const { win, doc, errors } = await openPage('admin/schedule.html', 'logistics', sessions.logistics)
    const addBtn = doc.querySelector('[data-bs-target="#addModal"]')
    addBtn && addBtn.click()
    record('排班·新增排班弹窗人员下拉有数据', await waitFor(() => modalShown(doc, 'addModal') && doc.querySelectorAll('#ad-worker option').length > 0))
    const swapBtn = doc.querySelector('[data-bs-target="#swapModal"]')
    swapBtn && swapBtn.click()
    record('排班·调班弹窗选项有数据', await waitFor(() => modalShown(doc, 'swapModal') && doc.querySelectorAll('#sw-a option').length > 0))
    const tempBtn = doc.querySelector('[data-bs-target="#tempModal"]')
    tempBtn && tempBtn.click()
    record('排班·临时加派弹窗人员下拉有数据', await waitFor(() => doc.querySelectorAll('#tp-worker option').length > 0))
    // 自动排班弹窗
    const autoBtn = doc.querySelector('[data-bs-target="#autoModal"]')
    if (autoBtn) {
      autoBtn.click()
      record('排班·自动排班弹窗打开', await waitFor(() => modalShown(doc, 'autoModal')))
      record('排班·自动排班默认日期已填充', !!doc.getElementById('au-start').value && !!doc.getElementById('au-end').value)
    } else {
      record('排班·自动排班入口（未找到按钮，跳过）', true)
    }
    record('排班·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 6. 业主评价：回访整改 / 详情弹窗 ----------
  {
    const { win, doc, errors } = await openPage('admin/evaluations.html', 'logistics', sessions.logistics)
    const viewBtn = doc.querySelector('[data-view]')
    viewBtn && viewBtn.click()
    record('评价·详情按钮打开详情弹窗', await waitFor(() => modalShown(doc, 'evalDetailModal')))
    const followBtn = doc.querySelector('[data-follow]')
    if (followBtn) {
      followBtn.click()
      record('评价·回访整改弹窗打开', await waitFor(() => modalShown(doc, 'followModal')))
    } else {
      record('评价·回访整改弹窗打开（无待回访数据，跳过）', true)
    }
    record('评价·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 7. 系统管理：新增用户 / 公告发布 ----------
  {
    const { win, doc, errors } = await openPage('admin/users.html', 'sysadmin', sessions.sysadmin)
    const noticeBtn = doc.querySelector('[data-bs-target="#noticeModal"]')
    noticeBtn && noticeBtn.click()
    record('系统管理·公告弹窗打开', await waitFor(() => modalShown(doc, 'noticeModal')))
    doc.getElementById('nt-title').value = '按钮冒烟测试公告'
    doc.getElementById('nt-content').value = '验证公告发布按钮可用'
    doc.getElementById('nt-save').click()
    const saved = await waitFor(() => doc.body.textContent.includes('按钮冒烟测试公告'), 3000)
    record('系统管理·公告发布后列表出现新公告', saved)
    record('系统管理·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 8. 维修端：完成维修弹窗（物资下拉来自后端） ----------
  {
    const { win, doc, errors } = await openPage('worker/tasks.html', 'worker', sessions.worker)
    // 演示数据中 worker1 有处理中工单；若无则跳过
    const finishBtn = doc.querySelector('[data-finish]')
    if (finishBtn) {
      finishBtn.click()
      const opened = await waitFor(() => modalShown(doc, 'finishModal'))
      const optCount = doc.querySelectorAll('#materials-box .m-item option').length
      record('维修端·完成维修弹窗打开且物资下拉有数据', opened && optCount > 0, `opened=${opened} options=${optCount}`)
    } else {
      record('维修端·完成维修弹窗（当前无处理中工单，跳过）', true)
    }
    record('维修端·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 9. 业主端：报修弹窗 ----------
  {
    const { win, doc, errors } = await openPage('owner/my-repairs.html', 'owner', sessions.owner)
    const repairBtn = doc.querySelector('[data-bs-target="#repairModal"]')
    repairBtn && repairBtn.click()
    record('业主端·报修弹窗打开并回填房号', await waitFor(() => modalShown(doc, 'repairModal') && doc.getElementById('r-room').value.length > 0),
      'room=' + doc.getElementById('r-room').value)
    record('业主端·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 10. 看板：页面正常渲染 ----------
  {
    const { win, doc, errors } = await openPage('admin/dashboard.html', 'logistics', sessions.logistics, { echartsStub: true })
    record('看板·汇总卡片渲染', doc.querySelectorAll('#dash-stats .stat-card').length >= 4)
    record('看板·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 11. 业主端：详情/进度按钮（用户反馈项） ----------
  {
    const { win, doc, errors } = await openPage('owner/my-repairs.html', 'owner', sessions.owner)
    const detailBtn = doc.querySelector('[data-detail]')
    if (detailBtn) {
      detailBtn.click()
      const opened = await waitFor(() => modalShown(doc, 'detailModal'))
      const hasTimeline = doc.getElementById('d-body').textContent.includes('处理进度')
      record('业主端·「详情/进度」打开弹窗并渲染时间线', opened && hasTimeline, `opened=${opened}`)
    } else {
      record('业主端·「详情/进度」（无工单数据，跳过）', true)
    }
    record('业主端·详情无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 12. 维修留档：查看详情按钮（用户反馈项） ----------
  {
    const { win, doc, errors } = await openPage('admin/archive.html', 'logistics', sessions.logistics)
    const btn = doc.querySelector('[data-detail]')
    if (btn) {
      btn.click()
      const opened = await waitFor(() => modalShown(doc, 'detailModal'))
      const hasContent = doc.getElementById('d-body').textContent.includes('维修内容')
      record('维修留档·「查看详情」打开弹窗并渲染内容', opened && hasContent, `opened=${opened}`)
    } else {
      record('维修留档·「查看详情」（无留档数据，跳过）', true)
    }
    record('维修留档·详情无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 13. 业主评价：详情弹窗（用户反馈项，已由提示条改为弹窗） ----------
  {
    const { win, doc, errors } = await openPage('admin/evaluations.html', 'logistics', sessions.logistics)
    const btn = doc.querySelector('[data-view]')
    if (btn) {
      btn.click()
      const opened = await waitFor(() => modalShown(doc, 'evalDetailModal'))
      record('业主评价·「详情」打开详情弹窗', opened)
    } else {
      record('业主评价·「详情」（无评价数据，跳过）', true)
    }
    record('业主评价·详情弹窗无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 14. 系统管理：停用/启用按钮（用户反馈项） ----------
  {
    const { win, doc, errors } = await openPage('admin/users.html', 'sysadmin', sessions.sysadmin)
    // 选择一个非系统管理员的“停用”按钮（系统管理员受保护，不可停用）
    const rows = Array.from(doc.querySelectorAll('#user-list tbody tr'))
    const targetRow = rows.find((tr) => tr.textContent.includes('业主') && tr.querySelector('[data-toggle]'))
    const toggleBtn = targetRow && targetRow.querySelector('[data-toggle]')
    if (toggleBtn) {
      const uid = toggleBtn.getAttribute('data-toggle')
      const res = await win.eval(`window.HL.api.user.toggleEnabled(${JSON.stringify(uid)}).then(function(u){return {ok:true,enabled:u.enabled}}).catch(function(e){return {ok:false,msg:e.message}})`)
      record('系统管理·「停用」接口生效（不再提示用户不存在）', res.ok === true, res.msg)
      if (res.ok) await win.eval(`window.HL.api.user.toggleEnabled(${JSON.stringify(uid)}).catch(function(){})`)
      // 页面按钮点击后应刷新列表
      toggleBtn.click()
      const refreshed = await waitFor(() => doc.querySelectorAll('#user-list tbody tr').length > 0, 3000)
      record('系统管理·点击「停用」后列表刷新', refreshed)
    } else {
      record('系统管理·「停用」（无可用用户，跳过）', true)
    }
    record('系统管理·停用无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 15. 主页：卡片悬浮/点击覆盖层（用户反馈项） ----------
  {
    const { win, doc, errors } = await openPage('index.html', 'owner', sessions.owner)
    const card = doc.querySelector('.hl-feature-card')
    const link = card && card.querySelector('.stretched-link')
    const posRel = card ? win.getComputedStyle(card).position === 'relative' : false
    // jsdom 不实现 offsetParent，改用样式表规则判定覆盖层是否被限制在卡片内
    const ruleLimitedToCard = Array.from(doc.styleSheets || []).some((ss) => {
      try {
        return Array.from(ss.cssRules || []).some(
          (r) => r.selectorText === '.hl-feature-card' && /position:\s*relative/.test(r.style && r.style.cssText)
        )
      } catch { return false }
    })
    record('主页·快捷卡片为定位祖先（覆盖层不外溢）', posRel && ruleLimitedToCard && !!link,
      `position=${card && win.getComputedStyle(card).position} rule=${ruleLimitedToCard}`)
    // 悬浮样式存在性
    const hoverRule = Array.from(doc.styleSheets || []).some((ss) => {
      try { return Array.from(ss.cssRules || []).some((r) => r.selectorText === '.hl-feature-card:hover') } catch { return false }
    })
    record('主页·卡片悬浮样式生效', hoverRule || !!win.getComputedStyle(card).transition)
    record('主页·无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 16. 接线员工作台：代报表单可用 ----------
  {
    const { win, doc, errors } = await openPage('dispatcher/workbench.html', 'dispatcher', sessions.dispatcher)
    record('接线员·工作台表单渲染', doc.querySelectorAll('#ow-type option').length >= 5 && !!doc.getElementById('ow-owner'))
    record('接线员·待处理列表渲染', doc.querySelectorAll('#pending-list table tbody tr').length >= 1)
    record('接线员·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 17. 设备台账：新增 / 编辑 / 发起维保 ----------
  {
    const { win, doc, errors } = await openPage('admin/equipment.html', 'logistics', sessions.logistics)
    doc.getElementById('btn-add-equip').click()
    record('设备台账·新增设备弹窗打开', await waitFor(() => modalShown(doc, 'equipModal')))
    const edit = doc.querySelector('[data-edit-eq]')
    edit && edit.click()
    record('设备台账·编辑设备弹窗回填编号', await waitFor(() => modalShown(doc, 'equipModal') && doc.getElementById('eq-code').value.length > 0))
    const mBtn = doc.querySelector('[data-maintain]')
    mBtn && mBtn.click()
    record('设备台账·发起维保弹窗打开', await waitFor(() => modalShown(doc, 'maintainModal')))
    record('设备台账·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 18. 巡检管理 / 我的巡检 ----------
  {
    const { win, doc, errors } = await openPage('admin/inspection.html', 'logistics', sessions.logistics)
    doc.getElementById('btn-add-plan').click()
    record('巡检管理·新增计划弹窗打开', await waitFor(() => modalShown(doc, 'planModal')))
    const ib = doc.querySelector('[data-inspect]')
    ib && ib.click()
    record('巡检管理·立即巡检弹窗打开', await waitFor(() => modalShown(doc, 'inspectModal') && doc.getElementById('ins-info').textContent.length > 0))
    record('巡检管理·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }
  {
    const { win, doc, errors } = await openPage('worker/inspection.html', 'worker', sessions.worker)
    const ib = doc.querySelector('[data-inspect]')
    ib && ib.click()
    record('我的巡检·巡检打卡弹窗打开', await waitFor(() => modalShown(doc, 'inspectModal')))
    record('我的巡检·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 19. 消防安全 ----------
  {
    const { win, doc, errors } = await openPage('admin/fire.html', 'logistics', sessions.logistics)
    doc.getElementById('btn-add-fire').click()
    record('消防安全·新增设施弹窗打开', await waitFor(() => modalShown(doc, 'fireModal')))
    const cb = doc.querySelector('[data-check-fire]')
    cb && cb.click()
    record('消防安全·登记检查弹窗打开', await waitFor(() => modalShown(doc, 'fireCheckModal') && doc.getElementById('fc-info').textContent.length > 0))
    record('消防安全·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 20. 维保工单 ----------
  {
    const { win, doc, errors } = await openPage('admin/maintenance.html', 'logistics', sessions.logistics)
    doc.getElementById('btn-add-mo').click()
    record('维保工单·新增工单弹窗打开', await waitFor(() => modalShown(doc, 'moModal')))
    const fb = doc.querySelector('[data-mo-finish], [data-mo-start]')
    fb && fb.click()
    await new Promise((r) => setTimeout(r, 1000))
    const ok = (fb && fb.hasAttribute('data-mo-finish')) ? modalShown(doc, 'finishModal') : !!doc.querySelector('#mo-list table tbody tr')
    record('维保工单·操作按钮有响应', ok)
    record('维保工单·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 21. 保安管理 ----------
  {
    const { win, doc, errors } = await openPage('admin/security.html', 'logistics', sessions.logistics)
    doc.getElementById('btn-add-shift').click()
    record('保安管理·新增排班弹窗打开', await waitFor(() => modalShown(doc, 'shiftModal')))
    const vb = doc.getElementById('btn-add-visitor')
    vb && vb.click()
    record('保安管理·访客登记弹窗打开', await waitFor(() => modalShown(doc, 'visitorModal')))
    const eb = doc.getElementById('btn-add-event')
    eb && eb.click()
    record('保安管理·事件上报弹窗打开', await waitFor(() => modalShown(doc, 'eventModal')))
    // 切换页签
    const tabVis = doc.querySelector('[data-tab="tab-visitors"]')
    if (tabVis) {
      tabVis.click()
      await new Promise((r) => setTimeout(r, 300))
      record('保安管理·页签可切换（访客台账）', doc.getElementById('tab-visitors') && doc.getElementById('tab-visitors').style.display !== 'none')
    } else {
      record('保安管理·页签可切换（无 data-tab，跳过）', true)
    }
    // v8：巡逻排班页签 + 新增巡逻排班弹窗
    const pTab = doc.querySelector('[data-tab="pshift"]')
    pTab && pTab.click()
    await new Promise((r) => setTimeout(r, 900))
    record('保安管理·巡逻排班页签展示 7 天巡逻安排',
      !!doc.getElementById('tab-pshift') && doc.getElementById('tab-pshift').style.display !== 'none' && doc.querySelectorAll('#pshift-grid table tbody tr').length >= 5)
    doc.getElementById('btn-add-pshift').click()
    record('保安管理·新增巡逻排班弹窗打开（保安与 4 个巡逻区域）', await waitFor(() => modalShown(doc, 'pshiftModal') && doc.querySelectorAll('#ps-staff option').length >= 3 && doc.querySelectorAll('#ps-area option').length === 4))
    record('保安管理·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }
  {
    const { win, doc, errors } = await openPage('security/workbench.html', 'security', sessions.security)
    record('门岗工作台·统计与在访访客渲染', doc.querySelectorAll('#wb-stats .stat-card').length >= 4 && doc.getElementById('wb-visitors').textContent.trim().length > 10)
    record('门岗工作台·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 22. 车辆出入 ----------
  {
    const { win, doc, errors } = await openPage('admin/vehicles.html', 'logistics', sessions.logistics)
    doc.getElementById('btn-add-space').click()
    record('车辆出入·新增车位弹窗打开', await waitFor(() => modalShown(doc, 'spaceModal')))
    doc.getElementById('btn-add-vehicle').click()
    record('车辆出入·新增车辆弹窗打开', await waitFor(() => modalShown(doc, 'vehicleModal')))
    const ab = doc.getElementById('btn-add-access')
    ab && ab.click()
    record('车辆出入·手动登记出入弹窗打开', await waitFor(() => modalShown(doc, 'accessModal')))
    record('车辆出入·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 23. 绿化养护 ----------
  {
    const { win, doc, errors } = await openPage('admin/greening.html', 'logistics', sessions.logistics)
    doc.getElementById('btn-area-add').click()
    record('绿化养护·新增区域弹窗打开', await waitFor(() => modalShown(doc, 'areaModal')))
    doc.getElementById('btn-task-add').click()
    record('绿化养护·新增任务弹窗打开', await waitFor(() => modalShown(doc, 'taskModal')))
    const cb = doc.querySelector('[data-task-checkin]')
    cb && cb.click()
    record('绿化养护·完成打卡弹窗打开', await waitFor(() => modalShown(doc, 'checkinModal')))
    record('绿化养护·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }
  {
    const { win, doc, errors } = await openPage('gardener/tasks.html', 'greening', sessions.greening)
    const cb = doc.querySelector('[data-gt-checkin]')
    cb && cb.click()
    record('我的养护·完成打卡弹窗打开', await waitFor(() => modalShown(doc, 'gtCheckinModal')))
    record('我的养护·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 24. 业主档案 / 我的档案 ----------
  {
    const { win, doc, errors } = await openPage('admin/owners.html', 'logistics', sessions.logistics)
    doc.getElementById('btn-owner-add').click()
    record('业主档案·新增业主弹窗打开', await waitFor(() => modalShown(doc, 'ownerModal')))
    const vb = doc.querySelector('[data-owner-view]')
    vb && vb.click()
    const drawerReady = await waitFor(() => doc.getElementById('ownerDrawerBody').textContent.trim().length > 30, 3500)
    record('业主档案·查看档案抽屉渲染内容', drawerReady)
    record('业主档案·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }
  {
    const { win, doc, errors } = await openPage('owner/profile.html', 'owner', sessions.owner)
    const eb = doc.getElementById('btn-edit-contact')
    eb && eb.click()
    record('我的档案·编辑联系方式弹窗打开并回填', await waitFor(() => modalShown(doc, 'contactModal') && doc.getElementById('ct-phone').value.length > 0))
    record('我的档案·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  // ---------- 25. v9 小区总览 / 物业收费 / 装修备案 / 业主议事 ----------
  {
    const { win, doc, errors } = await openPage('admin/community.html', 'logistics', sessions.logistics)
    const cardReady = await waitFor(() => doc.querySelectorAll('#building-grid .cm-bcard').length === 35, 5000)
    record('小区总览·35 栋楼栋卡片渲染', cardReady)
    const card = doc.querySelector('#building-grid .cm-bcard')
    card && card.click()
    record('小区总览·点击楼栋打开详情弹窗', await waitFor(() => modalShown(doc, 'buildingModal') && doc.getElementById('bm-body').textContent.trim().length > 30, 4000))
    record('小区总览·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }
  {
    const { win, doc, errors } = await openPage('admin/billing.html', 'logistics', sessions.logistics)
    record('物业收费·账单列表渲染', await waitFor(() => doc.querySelectorAll('#bill-list table tbody tr').length > 0, 5000))
    doc.getElementById('btn-add-bill').click()
    record('物业收费·新增账单弹窗打开', await waitFor(() => modalShown(doc, 'billModal')))
    record('物业收费·新增账单业主下拉含 60 户', await waitFor(() => doc.querySelectorAll('#bm-owner option').length >= 60, 4000))
    record('物业收费·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }
  {
    const { win, doc, errors } = await openPage('admin/renovation.html', 'logistics', sessions.logistics)
    record('装修备案·备案列表渲染', await waitFor(() => doc.querySelectorAll('#reno-list table tbody tr').length >= 10, 5000))
    doc.getElementById('reno-btn-add').click()
    record('装修备案·新增备案弹窗打开', await waitFor(() => modalShown(doc, 'addModal')))
    record('装修备案·新增备案业主下拉可见', await waitFor(() => doc.querySelectorAll('#add-owner option').length >= 60, 5000))
    record('装修备案·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }
  {
    const { win, doc, errors } = await openPage('admin/renovation.html', 'logistics', sessions.logistics)
    const approveBtn = await (async () => { await waitFor(() => doc.querySelector('#reno-list [data-op="approve"]'), 5000); return doc.querySelector('#reno-list [data-op="approve"]') })()
    approveBtn && approveBtn.click()
    record('装修备案·待审核记录打开审核弹窗', await waitFor(() => modalShown(doc, 'reviewModal')))
    record('装修备案·审核弹窗操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }
  {
    const { win, doc, errors } = await openPage('admin/votes.html', 'logistics', sessions.logistics)
    record('业主议事·议题卡片渲染', await waitFor(() => doc.querySelectorAll('#vote-list .vote-card').length === 4, 5000))
    doc.getElementById('btn-new-vote').click()
    record('业主议事·发起议题弹窗打开', await waitFor(() => modalShown(doc, 'voteModal')))
    record('业主议事·默认生成 3 个选项输入', await waitFor(() => doc.querySelectorAll('#vf-options .vote-option-input-row').length >= 3, 2500))
    record('业主议事·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }
  {
    const { win, doc, errors } = await openPage('owner/billing.html', 'owner', sessions.owner)
    record('我的账单·账单列表渲染', await waitFor(() => doc.querySelectorAll('#ob-list table tbody tr').length >= 1, 5000))
    const payBtn = doc.querySelector('[data-ob-pay]')
    payBtn && payBtn.click()
    record('我的账单·点击去缴费打开缴费弹窗', await waitFor(() => modalShown(doc, 'ownerPayModal')))
    record('我的账单·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }
  {
    const { win, doc, errors } = await openPage('owner/renovation.html', 'owner', sessions.owner)
    record('我的装修·统计卡渲染', await waitFor(() => doc.querySelectorAll('#own-stats .stat-card').length >= 5, 4000))
    const addBtn = doc.getElementById('own-btn-add')
    addBtn && addBtn.click()
    record('我的装修·提交装修备案弹窗打开', await waitFor(() => modalShown(doc, 'ownAddModal')))
    record('我的装修·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }
  {
    const { win, doc, errors } = await openPage('owner/votes.html', 'owner', sessions.owner)
    record('业主投票·议题卡片与选项渲染', await waitFor(() => doc.querySelectorAll('#vote-list .vote-card').length === 4 && doc.querySelectorAll('.vote-radio').length >= 2, 5000))
    const castBtn = Array.from(doc.querySelectorAll('[data-cast-vote]')).find((b) => !b.disabled)
    const voteCard = castBtn && castBtn.closest('.vote-card')
    const voteId = voteCard && voteCard.getAttribute('data-vote-id')
    const radio = voteCard && voteCard.querySelector('.vote-radio')
    if (radio) { radio.checked = true; radio.dispatchEvent(new win.Event('change', { bubbles: true })) }
    record('业主投票·选择选项高亮', await waitFor(() => !!radio && radio.closest('.vote-choice').classList.contains('is-selected'), 1500))
    if (castBtn && radio) castBtn.click()
    record('业主投票·提交投票后刷新为结果视图', await waitFor(() => !!voteId && !!doc.querySelector('[data-vote-id="' + voteId + '"]') && !doc.querySelector('[data-vote-id="' + voteId + '"] [data-cast-vote]'), 6000))
    record('业主投票·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  const fail = results.filter((r) => !r.ok)
  const realUnhandled = [...new Set(unhandled)].filter((m) => !IGNORED.some((re) => re.test(m)))
  if (realUnhandled.length) {
    console.log('\n未处理的 Promise 拒绝：')
    realUnhandled.forEach((m) => console.log('  - ' + m))
  }
  console.log(`\n== 按钮交互冒烟：${results.length - fail.length}/${results.length} 通过 ==`)
  if (fail.length) {
    console.log('失败项：', fail.map((f) => f.name).join('、'))
    process.exit(1)
  }
}

main().catch((e) => {
  console.error('执行异常:', e)
  process.exit(1)
})