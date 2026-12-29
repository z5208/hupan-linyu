/*!
 * 看板统计 API：聚合各业务域数据，供 ECharts 展示
 */
(function (window) {
  'use strict'
  const { mock, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const DASHBOARD = {
    /** 汇总卡片 */
    summary: apiGet('/api/dashboard/summary', 'GET', () => {
      const orders = DB.repairOrders.filter((o) => !o.draft)
      const done = orders.filter((o) => o.status === 2)
      const onTime = done.filter((o) => {
        const hours = (new Date(o.finishedAt) - new Date(o.createdAt)) / 3600000
        const limit = o.priority >= 2 ? 24 : o.priority === 1 ? 48 : 120
        return hours <= limit
      })
      return {
        totalOrders: orders.length,
        pending: orders.filter((o) => o.status === 0).length,
        processing: orders.filter((o) => o.status === 1).length,
        done: done.length,
        totalArchives: DB.repairArchives.length,
        pendingUrgent: orders.filter((o) => o.status === 0 && o.priority >= 1).length,
        onTimeRate: done.length ? Math.round((onTime.length / done.length) * 100) : 100,
        lowStockCount: DB.warehouseItems.filter((i) => i.stock <= i.threshold).length,
        todayDuty: DB.schedules.filter((s) => s.date === new Date().toISOString().slice(0, 10)).length
      }
    }),

    /** 各楼栋报修数量 */
    byBuilding: apiGet('/api/dashboard/building', 'GET', () => {
      const map = {}
      DB.repairOrders.filter((o) => !o.draft).forEach((o) => { map[o.building] = (map[o.building] || 0) + 1 })
      return map
    }),

    /** 最近 7 天工单趋势 */
    trend: apiGet('/api/dashboard/trend', 'GET', () => {
      const days = []
      const counts = []
      for (let i = 6; i >= 0; i--) {
        const d = new Date()
        d.setDate(d.getDate() - i)
        days.push(`${d.getMonth() + 1}/${d.getDate()}`)
        const iso = d.toISOString().slice(0, 10)
        counts.push(DB.repairOrders.filter((o) => !o.draft && o.createdAt.slice(0, 10) === iso).length)
      }
      return { days, counts }
    }),

    /** 工单状态分布 */
    statusDist: apiGet('/api/dashboard/statusDist', 'GET', () => {
      const list = DB.repairOrders.filter((o) => !o.draft)
      return [
        { name: '待处理', value: list.filter((o) => o.status === 0).length },
        { name: '处理中', value: list.filter((o) => o.status === 1).length },
        { name: '已完成', value: list.filter((o) => o.status === 2).length }
      ]
    }),

    /** 评价星级分布 */
    evalDist: apiGet('/api/dashboard/evalDist', 'GET', () => {
      const dist = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 }
      DB.evaluations.forEach((e) => { dist[e.score] += 1 })
      return [1, 2, 3, 4, 5].map((s) => ({ name: `${s} 星`, value: dist[s] }))
    }),

    /** 维修人员工单量排行 */
    workerRank: apiGet('/api/dashboard/workerRank', 'GET', () => {
      const map = {}
      DB.repairOrders.filter((o) => o.assignedWorkerName).forEach((o) => {
        map[o.assignedWorkerName] = (map[o.assignedWorkerName] || 0) + 1
      })
      return Object.entries(map).map(([name, value]) => ({ name, value }))
    }),

    /** 待处理紧急工单 */
    urgentPending: apiGet('/api/dashboard/urgent', 'GET', () =>
      dbApi.clone(DB.repairOrders.filter((o) => !o.draft && o.status === 0 && o.priority >= 1).sort((a, b) => b.priority - a.priority || new Date(a.createdAt) - new Date(b.createdAt)))
    ),

    /** 当班维修人员 */
    onDutyWorkers: apiGet('/api/dashboard/duty', 'GET', (date) => {
      const key = date || new Date().toISOString().slice(0, 10)
      return dbApi.clone(DB.schedules.filter((s) => s.date === key).map((s) => s.workerName))
    }),

    /** 库存预警简表 */
    lowStock: apiGet('/api/dashboard/lowStock', 'GET', () =>
      dbApi.clone(DB.warehouseItems.filter((i) => i.stock <= i.threshold).sort((a, b) => a.stock / a.threshold - b.stock / b.threshold))
    )
,

    /** 维修人员绩效报表（完成量/平均工时/及时率/评分/回访） */
    workerReport: apiGet('/api/dashboard/workerReport', () => [])
, 

    /** 平台运行态势（v5）：设备/巡检/消防/电梯/保安/车辆/绿化/证书 */
    platform: apiGet('/api/dashboard/platform', 'GET', () => ({}))
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { dashboard: DASHBOARD })
})(window)