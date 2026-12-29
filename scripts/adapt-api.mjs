/**
 * API 层后端适配脚本：
 * 将 webapp/assets/js/api/ 下的业务域文件由纯 Mock（mock((...) => ...)）
 * 注册为「后端路由 + Mock 兜底」双模式（apiFn(url, method, handler) / apiGet）。
 *
 * 用法：node scripts/adapt-api.mjs
 * 说明：函数名出现在映射表中 -> 注册后端路由；
 *       值 null 或不在表中的函数保持原 Mock 实现（纯静态/演示辅助）。
 */
import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const webapp = resolve(dirname(fileURLToPath(import.meta.url)), '..', 'src', 'main', 'webapp')

/** 函数 -> [URL, 方法]；null 表示保持 Mock（纯静态数据，前后端形态一致） */
const MAP = {
  'order.js': {
    list: ['/api/order/list', 'GET'],
    detail: ['/api/order/detail', 'GET'],
    submit: ['/api/order/submit', 'POST'],
    demoCreate: ['/api/order/demoCreate', 'POST'],
    accept: ['/api/order/accept', 'POST'],
    dispatch: ['/api/order/dispatch', 'POST'],
    startWork: ['/api/order/start', 'POST'],
    complete: ['/api/order/complete', 'POST'],
    statsByBuilding: ['/api/order/building', 'GET'],
    urgentPending: ['/api/order/urgent', 'GET'],
    logs: null
  },
  'warehouse.js': {
    listItems: ['/api/warehouse/items', 'GET'],
    categories: ['/api/warehouse/categories', 'GET'],
    createItem: ['/api/warehouse/save', 'POST'],
    updateItem: ['/api/warehouse/save', 'POST'],
    warnings: ['/api/warehouse/warnings', 'GET'],
    flows: ['/api/warehouse/flows', 'GET'],
    stockIn: ['/api/warehouse/stockIn', 'POST'],
    stockOut: ['/api/warehouse/stockOut', 'POST'],
    stockCheck: ['/api/warehouse/stockCheck', 'POST']
  },
  'archive.js': {
    list: ['/api/archive/list', 'GET'],
    detail: ['/api/archive/detail', 'GET'],
    byOrder: null
  },
  'evaluation.js': {
    submit: ['/api/evaluation/submit', 'POST'],
    list: ['/api/evaluation/list', 'GET'],
    stats: ['/api/evaluation/stats', 'GET'],
    handleFollowUp: ['/api/evaluation/followup', 'POST']
  },
  'schedule.js': {
    list: ['/api/schedule/list', 'GET'],
    dutyByDate: ['/api/schedule/duty', 'GET'],
    shifts: null,
    save: ['/api/schedule/save', 'POST'],
    swap: ['/api/schedule/swap', 'POST'],
    addTemp: ['/api/schedule/temp', 'POST'],
    remove: ['/api/schedule/delete', 'POST'],
    mySchedule: ['/api/schedule/mine', 'GET']
  },
  'priority.js': {
    levels: ['/api/priority/levels', 'GET'],
    updateLevel: ['/api/priority/update', 'POST'],
    createLevel: ['/api/priority/create', 'POST'],
    removeLevel: ['/api/priority/delete', 'POST'],
    overdueAlerts: ['/api/priority/alerts', 'GET'],
    rules: null
  },
  'user.js': {
    list: ['/api/user/list', 'GET'],
    create: ['/api/user/create', 'POST'],
    update: ['/api/user/update', 'POST'],
    resetPassword: ['/api/user/reset', 'POST'],
    toggleEnabled: ['/api/user/toggle', 'POST']
  },
  'dashboard.js': {
    summary: ['/api/dashboard/summary', 'GET'],
    byBuilding: ['/api/dashboard/building', 'GET'],
    trend: ['/api/dashboard/trend', 'GET'],
    statusDist: ['/api/dashboard/statusDist', 'GET'],
    evalDist: ['/api/dashboard/evalDist', 'GET'],
    workerRank: ['/api/dashboard/workerRank', 'GET'],
    urgentPending: ['/api/dashboard/urgent', 'GET'],
    onDutyWorkers: ['/api/dashboard/duty', 'GET'],
    lowStock: ['/api/dashboard/lowStock', 'GET']
  }
}

let changed = 0
for (const [file, fns] of Object.entries(MAP)) {
  const path = resolve(webapp, 'assets', 'js', 'api', file)
  let code = readFileSync(path, 'utf8')
  let fileChanged = false
  for (const [fnName, route] of Object.entries(fns)) {
    if (!route) continue
    const [url, method] = route
    const re = new RegExp(`^(\\s*)(${fnName}):\\s*mock\\(\\(`, 'm')
    if (!re.test(code)) {
      console.log(`[跳过] ${file}#${fnName}（未找到 mock 定义）`)
      continue
    }
    const factory = method === 'GET' ? 'apiGet' : 'apiFn'
    code = code.replace(re, `$1${fnName}: ${factory}('${url}', '${method}', (`)
    fileChanged = true
  }
  if (fileChanged) {
    writeFileSync(path, code)
    changed++
    console.log(`[已适配] ${file}`)
  }
}
console.log(`\nAPI 层适配完成：${changed} 个文件注册后端路由（USE_MOCK=false 时生效）`)