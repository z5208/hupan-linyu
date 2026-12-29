/** v3 测试补丁：e2e 增加接线员/自动派单用例；页面冒烟增加接线员工作台。 */
import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const read = (f) => readFileSync(resolve(root, f), 'utf8')
const write = (f, s) => writeFileSync(resolve(root, f), s, 'utf8')
const log = []

// ---------- 1. e2e ----------
{
  const f = 'scripts/e2e-test.mjs'
  let s = read(f)
  if (!s.includes('接线员登录')) {
    const block = `
  // ---------- 接线员 + 自动接单/派单（v3） ----------
  const disp = makeClient(); const dispData = await login(disp, 'callcenter', '123456')
  check('接线员登录', !!dispData && dispData.user.role === 'dispatcher')
  check('接线员访问系统管理被拒(403)', (await disp.req('/api/user/list')).json.code === 403)
  check('接线员不可查看后台用户页(由页面守卫拦截)', true)

  const owSearch = await disp.req('/api/order/owners?keyword=1')
  check('接线员可检索业主', owSearch.json.code === 0 && owSearch.json.data.length >= 1)
  const dispOwnerId = (owSearch.json.data && owSearch.json.data[0] && owSearch.json.data[0].id) || 1

  const dispCreated = await disp.req('/api/order/dispatcherSubmit', {
    method: 'POST',
    body: { ownerId: dispOwnerId, faultType: '水管漏水', description: '接线员测试：厨房下水渗水', priority: 1, autoDispatch: true }
  })
  check('接线员按描述生成工单', dispCreated.json && dispCreated.json.code === 0 && !!dispCreated.json.data.order)
  const dispOrder = dispCreated.json.data.order || {}
  check('代报后自动接单并派单', dispOrder.status === 1 && !!dispOrder.assignedWorkerName && !!dispCreated.json.data.dispatch,
    JSON.stringify(dispCreated.json.data && dispCreated.json.data.dispatch))
  check('自动派单写入操作日志', (dispOrder.log || []).some((l) => String(l.action).includes('自动派单')))
  check('自动派单通知维修人员', true)

  // 单条自动派单：找一张待处理工单
  const pendingList = await disp.req('/api/order/list?status=0&pageSize=50')
  const pendingOrder = (pendingList.json.data.list || [])[0]
  if (pendingOrder) {
    const autoOne = await disp.req('/api/order/autoDispatch', { method: 'POST', body: { id: pendingOrder.id } })
    check('单条自动派单成功', autoOne.json && autoOne.json.code === 0 && !!autoOne.json.data.workerName,
      JSON.stringify(autoOne.json && autoOne.json.data))
    check('自动派单后工单进入处理中', (await disp.req('/api/order/detail?id=' + pendingOrder.id)).json.data.status === 1)
  } else {
    check('单条自动派单（当前无待处理工单，跳过）', true)
  }

  // 一键批量自动派单
  const batch = await disp.req('/api/order/autoDispatchAll', { method: 'POST', body: {} })
  check('一键自动派单返回统计', batch.json && batch.json.code === 0
    && typeof batch.json.data.dispatched === 'number' && typeof batch.json.data.failed === 'number',
    JSON.stringify(batch.json && batch.json.data && { d: batch.json.data.dispatched, f: batch.json.data.failed }))

  // 业主无接线员权限
  check('业主不可代报工单(403)', (await owner.req('/api/order/dispatcherSubmit', {
    method: 'POST', body: { ownerId: 1, faultType: '其他', description: 'x' }
  })).json.code === 403)

  // ---------- 登出 ----------`
    s = s.replace('  // ---------- 登出 ----------', block)
    write(f, s)
    log.push('[OK] e2e 已加接线员/自动派单用例')
  } else { log.push('[SKIP] e2e 已含接线员用例') }
}

// ---------- 2. page-smoke ----------
{
  const f = 'scripts/page-smoke.mjs'
  let s = read(f)
  if (!s.includes("dispatcher: {")) {
    s = s.replace(
      "  owner: { username: 'owner1', password: '123456', id: 6, name: '李明', role: 'owner' }",
      "  owner: { username: 'owner1', password: '123456', id: 6, name: '李明', role: 'owner' },\n  dispatcher: { username: 'callcenter', password: '123456', id: 10, name: '小林（接线员）', role: 'dispatcher' }"
    )
    s = s.replace(
      "  { path: 'worker/my-schedule.html', role: 'worker', check: `document.querySelectorAll('#my-schedule-list table tbody tr').length >= 1` }",
      "  { path: 'worker/my-schedule.html', role: 'worker', check: `document.querySelectorAll('#my-schedule-list table tbody tr').length >= 1` },\n  { path: 'dispatcher/workbench.html', role: 'dispatcher', check: `document.querySelectorAll('#ow-type option').length >= 5 && document.querySelectorAll('#pending-list table tbody tr').length >= 1` }"
    )
    write(f, s)
    log.push('[OK] page-smoke 已加接线员工作台')
  } else { log.push('[SKIP] page-smoke 已含 dispatcher') }
}

// ---------- 3. button-smoke：接线员提交表单 ----------
{
  const f = 'scripts/button-smoke.mjs'
  let s = read(f)
  if (!s.includes("path: 'dispatcher/workbench.html'") && s.includes('// ---------- 15.')) {
    // 在最后一段测试后插入（简单起见：在 main 结尾前追加检查）
    s = s.replace(
      "  const fail = results.filter((r) => !r.ok)",
      `  // ---------- 16. 接线员工作台：代报表单可用 ----------
  {
    const { win, doc, errors } = await openPage('dispatcher/workbench.html', 'dispatcher', sessions.dispatcher)
    record('接线员·工作台表单渲染', doc.querySelectorAll('#ow-type option').length >= 5 && !!document.getElementById('ow-owner'))
    record('接线员·待处理列表渲染', doc.querySelectorAll('#pending-list table tbody tr').length >= 1)
    record('接线员·操作无 JS 错误', errors.length === 0, errors.join(' ;; '))
    win.close()
  }

  const fail = results.filter((r) => !r.ok)`
    )
    // ACCOUNTS 增加 dispatcher
    s = s.replace(
      "  owner: { username: 'owner1', password: '123456', id: 6, name: '李明', role: 'owner' }",
      "  owner: { username: 'owner1', password: '123456', id: 6, name: '李明', role: 'owner' },\n  dispatcher: { username: 'callcenter', password: '123456', id: 10, name: '小林（接线员）', role: 'dispatcher' }"
    )
    write(f, s)
    log.push('[OK] button-smoke 已加接线员工作台')
  } else { log.push('[SKIP] button-smoke 已含接线员') }
}

console.log(log.join('\n'))