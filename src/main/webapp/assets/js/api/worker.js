/*!
 * 维修人员基础数据 API：/api/worker/*
 * - list  维修人员列表（派单、排班下拉）
 * - me    当前登录维修人员档案
 * - items 可领用物资（含库存，维修领料用）
 * Mock 模式由内存种子数据合成，保证纯前端演示可用。
 */
(function (window) {
  'use strict'
  const { apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const WORKER = {
    list: apiGet('/api/worker/list', () => dbApi.clone(DB.workers)),

    me: apiGet('/api/worker/me', () => {
      const user = window.HL.currentUser() || {}
      return dbApi.clone(DB.workers.find((w) => w.userId === user.id) || null)
    }),

    items: apiGet('/api/worker/items', () =>
      dbApi.clone(DB.warehouseItems.map((it) => ({
        id: it.id, name: it.name, spec: it.spec, unit: it.unit, stock: it.stock
      })))
    )
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { worker: WORKER })
})(window)