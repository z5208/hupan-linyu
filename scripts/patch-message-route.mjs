/** 消息点击跳转（v3）：按消息类型/业务类型定位页面，并让目标页自动打开对应详情。 */
import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const webapp = resolve(root, 'src', 'main', 'webapp')
const read = (f) => readFileSync(resolve(webapp, f), 'utf8')
const write = (f, s) => writeFileSync(resolve(webapp, f), s, 'utf8')
const log = []

// ============================================================
// 1. layout-admin.js：消息项携带类型，点击后路由跳转
// ============================================================
{
  const f = 'assets/js/layout-admin.js'
  let s = read(f)

  // 1.1 消息项模板增加 data-type
  const oldItem = `'<a href="javascript:void(0)" class="d-block px-3 py-2 border-bottom text-decoration-none hl-msg-item" data-id="' + m.id + '" data-biz="' + esc(m.bizType || '') + '" data-bizid="' + (m.bizId || '') + '">'`
  const newItem = `'<a href="javascript:void(0)" class="d-block px-3 py-2 border-bottom text-decoration-none hl-msg-item" data-id="' + m.id + '" data-type="' + esc(m.type || '') + '" data-biz="' + esc(m.bizType || '') + '" data-bizid="' + (m.bizId || '') + '">'`
  if (!s.includes(oldItem)) { log.push('[SKIP] layout-admin 消息项模板未匹配') }
  else { s = s.split(oldItem).join(newItem); log.push('[OK] 消息项已携带 data-type') }

  // 1.2 点击处理：标记已读 + 跳转
  const oldClick = `        listEl.querySelectorAll('.hl-msg-item').forEach(function (el) {
          el.addEventListener('click', function () {
            const id = el.getAttribute('data-id')
            window.HL.api.message.read({ id: id }).then(refreshUnread).catch(function () {})
            el.querySelector('.badge') && el.querySelector('.badge').remove()
          })
        })`
  const newClick = `        listEl.querySelectorAll('.hl-msg-item').forEach(function (el) {
          el.addEventListener('click', function (e) {
            e.preventDefault()
            const id = el.getAttribute('data-id')
            const target = messageRoute({
              type: el.getAttribute('data-type'),
              bizType: el.getAttribute('data-biz'),
              bizId: el.getAttribute('data-bizid')
            })
            window.HL.api.message.read({ id: id }).catch(function () {})
            if (target) {
              window.location.href = target
            } else {
              refreshUnread()
            }
          })
        })`
  if (!s.includes(oldClick)) { log.push('[SKIP] layout-admin 点击处理未匹配') }
  else { s = s.split(oldClick).join(newClick); log.push('[OK] 消息点击改为跳转') }

  // 1.3 增加路由函数（放在 initMessages 之前）
  if (!s.includes('function messageRoute(')) {
    const routeFn = `  /**
   * 消息跳转目标：按"业务类型 + 当前角色"定位页面，并携带业务 id 供目标页自动打开详情。
   * - 工单类消息：业主/维修人员/后勤分别进入各自工单页，?orderId= 自动展开详情
   * - 评价类消息：后勤进入评价页 ?evaluationId= 自动展开评价详情；维修人员回任务页
   * - 其他：回角色首页
   */
  function messageRoute(m) {
    const user = window.HL.currentUser ? window.HL.currentUser() : null
    if (!user) return window.HL.rel('login.html')
    const role = user.role
    const biz = m.bizType || ''
    const id = m.bizId ? Number(m.bizId) : 0
    if (biz === 'order' && id > 0) {
      if (role === 'owner') return window.HL.rel('owner/my-repairs.html') + '?orderId=' + id
      if (role === 'worker') return window.HL.rel('worker/tasks.html') + '?orderId=' + id
      if (role === 'logistics' || role === 'sysadmin') return window.HL.rel('admin/orders.html') + '?orderId=' + id
    }
    if (biz === 'evaluation' && id > 0) {
      if (role === 'worker') return window.HL.rel('worker/tasks.html')
      if (role === 'logistics' || role === 'sysadmin') return window.HL.rel('admin/evaluations.html') + '?evaluationId=' + id
    }
    if (role === 'owner') return window.HL.rel('owner/my-repairs.html')
    if (role === 'worker') return window.HL.rel('worker/tasks.html')
    if (role === 'logistics') return window.HL.rel('admin/orders.html')
    return window.HL.rel('admin/dashboard.html')
  }

  /** 消息铃铛：拉取未读数与最近消息 */`
    s = s.replace('  /** 消息铃铛：拉取未读数与最近消息 */', routeFn)
    log.push('[OK] 已加入 messageRoute')
  } else {
    log.push('[SKIP] messageRoute 已存在')
  }

  write(f, s)
}

// ============================================================
// 2. 目标页自动打开详情
// ============================================================
// 2.1 后勤工单页
{
  const f = 'admin/orders.html'
  let s = read(f)
  if (!s.includes('__autoOrderId')) {
    s = s.replace(
      '    renderStats()\n    renderList()',
      `    // 消息通知跳转：?orderId=xx 自动打开工单详情
    var __autoOrderId = new URLSearchParams(location.search).get('orderId')
    if (__autoOrderId) {
      setTimeout(function () { openDetail(Number(__autoOrderId)) }, 400)
    }

    renderStats()
    renderList()`
    )
    write(f, s)
    log.push('[OK] 后勤工单页支持 ?orderId 自动展开')
  } else { log.push('[SKIP] 后勤工单页已支持') }
}

// 2.2 业主我的报修
{
  const f = 'owner/my-repairs.html'
  let s = read(f)
  if (!s.includes('__autoOrderId')) {
    s = s.replace(
      '    // 首次渲染由 auth.profile() 回调统一触发',
      `    // 消息通知跳转：?orderId=xx 自动打开工单详情
    var __autoOrderId = new URLSearchParams(location.search).get('orderId')
    if (__autoOrderId) {
      setTimeout(function () { openDetail(Number(__autoOrderId)) }, 600)
    }

    // 首次渲染由 auth.profile() 回调统一触发`
    )
    write(f, s)
    log.push('[OK] 业主报修页支持 ?orderId 自动展开')
  } else { log.push('[SKIP] 业主报修页已支持') }
}

// 2.3 维修端我的任务
{
  const f = 'worker/tasks.html'
  let s = read(f)
  if (!s.includes('__autoOrderId')) {
    s = s.replace(
      '    // 首次渲染由上面的 worker.me() 回调统一触发',
      `    // 消息通知跳转：?orderId=xx 自动打开工单详情
    var __autoOrderId = new URLSearchParams(location.search).get('orderId')
    if (__autoOrderId) {
      setTimeout(function () { openDetail(Number(__autoOrderId)) }, 700)
    }

    // 首次渲染由上面的 worker.me() 回调统一触发`
    )
    write(f, s)
    log.push('[OK] 维修端任务页支持 ?orderId 自动展开')
  } else { log.push('[SKIP] 维修端任务页已支持') }
}

// 2.4 评价页：?evaluationId 自动点开该条评价详情
{
  const f = 'admin/evaluations.html'
  let s = read(f)
  if (!s.includes('__autoEvalId')) {
    s = s.replace(
      '    renderAppeals()',
      `    renderAppeals()

    // 消息通知跳转：?evaluationId=xx 自动打开该评价详情（等待列表渲染完成后触发）
    var __autoEvalId = new URLSearchParams(location.search).get('evaluationId')
    if (__autoEvalId) {
      var __tries = 0
      var __timer = setInterval(function () {
        __tries++
        var btn = document.querySelector('[data-view="' + __autoEvalId + '"]')
        if (btn) { clearInterval(__timer); btn.click() }
        else if (__tries > 20) { clearInterval(__timer) }
      }, 250)
    }`
    )
    write(f, s)
    log.push('[OK] 评价页支持 ?evaluationId 自动展开')
  } else { log.push('[SKIP] 评价页已支持') }
}

console.log(log.join('\n'))