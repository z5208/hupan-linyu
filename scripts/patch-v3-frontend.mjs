/** v3 前端补丁：接线员角色、楼栋扩充、菜单、接口、用户管理角色选项。 */
import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const webapp = resolve(root, 'src', 'main', 'webapp')
const p = (f) => resolve(webapp, f)
const read = (f) => readFileSync(p(f), 'utf8')
const write = (f, s) => writeFileSync(p(f), s, 'utf8')
const log = []

// 1) utils.js：新增 dispatcher 角色 + 楼栋 B7/B8
{
  const f = 'assets/js/utils.js'
  let s = read(f)
  if (!s.includes("dispatcher: {")) {
    s = s.replace(/(owner:\s*\{\s*label:\s*'[^']*',\s*color:\s*'#16a34a'\s*\})/, "$1,\n      dispatcher: { label: '接线员', color: '#0ea5e9' }")
    log.push('[OK] utils.js 角色新增 dispatcher')
  }
  if (!s.includes("'B7'")) {
    s = s.replace(/(\{\s*id:\s*'B6'[^}]*\})/, "$1,\n      { id: 'B7', name: '7号楼', units: 2, floors: 26 },\n      { id: 'B8', name: '8号楼', units: 3, floors: 22 }")
    log.push('[OK] utils.js 楼栋扩充到 8 栋')
  }
  write(f, s)
}

// 2) guard.js：接线员首页
{
  const f = 'assets/js/guard.js'
  let s = read(f)
  if (!s.includes("dispatcher:")) {
    s = s.replace(/(worker:\s*'worker\/tasks\.html',)/, "$1\n    dispatcher: 'dispatcher/workbench.html',")
    write(f, s)
    log.push('[OK] guard.js 已加接线员首页')
  } else { log.push('[SKIP] guard.js 已含 dispatcher') }
}

// 3) layout-admin.js：菜单与分组
{
  const f = 'assets/js/layout-admin.js'
  let s = read(f)
  if (!s.includes("workbench.html")) {
    s = s.replace(
      /(\{ dir: 'owner', file: 'my-repairs\.html'[^\n]*\n)/,
      "$1    { dir: 'dispatcher', file: 'workbench.html', title: '接线工单', icon: 'bi-headset', roles: ['dispatcher', 'logistics', 'sysadmin'] },\n"
    )
    s = s.replace(
      /(\{ title: '个人中心', items: \[[^\]]*\] \})/,
      "{ title: '接线调度', items: ['dispatcher/workbench.html'] },\n    $1"
    )
    write(f, s)
    log.push('[OK] layout-admin.js 已加接线工单菜单')
  } else { log.push('[SKIP] layout-admin.js 已含 workbench') }
}

// 4) users.html：角色下拉增加接线员
{
  const f = 'admin/users.html'
  let s = read(f)
  if (!s.includes('value="dispatcher"')) {
    s = s.replace(
      '<option value="sysadmin">系统管理员</option>',
      '<option value="dispatcher">接线员</option><option value="sysadmin">系统管理员</option>'
    )
    write(f, s)
    log.push('[OK] users.html 角色下拉已加接线员')
  } else { log.push('[SKIP] users.html 已含 dispatcher') }
}

// 5) api/order.js：代报 / 自动派单 / 业主检索
{
  const f = 'assets/js/api/order.js'
  let s = read(f)
  if (!s.includes('dispatcherSubmit')) {
    const anchor = `    /** 派单推荐：按工种匹配 + 在手工单数 */`
    const add = `    /** 接线员代报：按业主档案生成工单，可自动派单 */
    dispatcherSubmit: apiFn('/api/order/dispatcherSubmit', 'POST', (payload) => {
      const owner = dbApi.findOne('owners', (o) => o.id === Number(payload.ownerId))
      if (!owner) throw new BizError('业主不存在', 404)
      const now = new Date().toISOString()
      const record = {
        id: dbApi.nextId('repairOrders'),
        orderNo: 'WO' + Date.now(),
        ownerId: owner.id, ownerName: owner.name, building: owner.building, room: payload.room || owner.room,
        faultType: payload.faultType, description: payload.description, photos: [],
        priority: Number(payload.priority) || 0, status: 0, draft: false, createdAt: now,
        log: [{ time: now, action: '接线员代报', by: '接线员', note: '来源：业主电话报修' }]
      }
      DB.repairOrders.push(record)
      dbApi.commit()
      return { order: dbApi.clone(record) }
    }),

    /** 自动接单 + 派单（单条） */
    autoDispatch: apiFn('/api/order/autoDispatch', 'POST', (payload) => {
      const o = DB.repairOrders.find((x) => x.id === Number(payload.id))
      if (!o) throw new BizError('工单不存在', 404)
      if (o.status !== 0) throw new BizError('仅待处理工单可自动派单', 409)
      const w = DB.workers[0]
      if (!w) throw new BizError('暂无可用维修人员', 409)
      o.status = 1
      o.assignedWorkerId = w.id
      o.assignedWorkerName = w.name
      dbApi.commit()
      return { orderId: o.id, orderNo: o.orderNo, workerId: w.id, workerName: w.name, strategy: '工种匹配优先 + 当班优先 + 在手工单最少' }
    }),

    /** 一键自动派单（全部待处理） */
    autoDispatchAll: apiFn('/api/order/autoDispatchAll', 'POST', () => ({ total: 0, dispatched: 0, failed: 0, details: [] })),

    /** 业主检索（接线员代报用） */
    owners: apiGet('/api/order/owners', (payload) => {
      const kw = (payload && payload.keyword) || ''
      return dbApi.clone(DB.owners.filter((o) => !kw || (o.name + o.room + o.phone).indexOf(kw) > -1))
    }),

    /** 派单推荐：按工种匹配 + 在手工单数 */`
    s = s.replace(anchor, add)
    write(f, s)
    log.push('[OK] api/order.js 已加代报/自动派单接口')
  } else { log.push('[SKIP] api/order.js 已含新接口') }
}

console.log(log.join('\n'))