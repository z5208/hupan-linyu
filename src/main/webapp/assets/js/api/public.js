/*!
 * 门户公开数据 API：/api/public/*
 * 仅聚合统计与公告，供游客首页使用（无需登录；后端 AuthFilter 白名单放行）。
 * Mock 模式（USE_MOCK=true）下由内存种子数据合成，保证纯前端演示可用。
 */
(function (window) {
  'use strict'
  const { mock, apiFn, apiGet, USE_MOCK } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const SITE = {
    /** 门户数据速览 */
    stats: apiGet('/api/public/stats', () => {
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
        pendingUrgent: orders.filter((o) => o.status === 0 && o.priority >= 1).length,
        onTimeRate: done.length ? Math.round((onTime.length / done.length) * 100) : 100,
        lowStockCount: DB.warehouseItems.filter((i) => i.stock <= i.threshold).length,
        todayDuty: DB.schedules.filter((s) => s.date === new Date().toISOString().slice(0, 10)).length
      }
    }),

    /** 门户公告 */
    notices: apiGet('/api/public/notices', () =>
      dbApi.clone(DB.notices.slice().sort((a, b) => (b.top - a.top) || b.time.localeCompare(a.time)))
    )
,

    /** 公开：故障类型与楼栋字典 */
    dict: apiGet('/api/public/dict', () => ({ faultTypes: window.HL.DICT.faultTypes, buildings: window.HL.DICT.buildings })),

    /** 公开：报修模板 */
    templates: apiGet('/api/public/templates', () => []),

    /** 公开：小区平面图数据（各栋报修数 + 责任维修人员） */
    map: apiGet('/api/public/map', () => ({ buildings: [], total: 0 }))
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { site: SITE })
  // 保留 mock 引用以便将来扩展仅在 Mock 模式可用的门户能力
  void mock
  void apiFn
  void USE_MOCK
})(window)