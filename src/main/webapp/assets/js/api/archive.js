/*!
 * 维修留档 API：每笔维修归档，可按楼栋/时间/工单号/维修人检索
 */
(function (window) {
  'use strict'
  const { mock, BizError, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const ARCHIVE = {
    /** 留档检索 */
    list: apiGet('/api/archive/list', 'GET', ({ building, startDate, endDate, keyword, page = 1, pageSize = 8 } = {}) => {
      let list = DB.repairArchives.map((a) => {
        const order = dbApi.findOne('repairOrders', (o) => o.id === a.orderId)
        return Object.assign({}, a, {
          building: order ? order.building : '',
          room: order ? order.room : '',
          faultType: order ? order.faultType : ''
        })
      })
      list = list.filter((a) => {
        if (building && a.building !== building) return false
        if (startDate && a.repairTime < new Date(startDate).toISOString()) return false
        if (endDate) {
          const end = new Date(endDate)
          end.setHours(23, 59, 59, 999)
          if (a.repairTime > end.toISOString()) return false
        }
        if (keyword) {
          const kw = String(keyword).toLowerCase()
          return [a.orderNo, a.workerName, a.content, a.building, a.room].some((v) => v && String(v).toLowerCase().includes(kw))
        }
        return true
      })
      list.sort((a, b) => new Date(b.repairTime) - new Date(a.repairTime))
      const total = list.length
      const start = (page - 1) * pageSize
      return { list: dbApi.clone(list.slice(start, start + pageSize)), total }
    }),

    /** 留档详情 */
    detail: apiGet('/api/archive/detail', 'GET', (id) => {
      const archive = dbApi.findOne('repairArchives', (a) => a.id === Number(id))
      if (!archive) throw new BizError('留档不存在', 404)
      const order = dbApi.findOne('repairOrders', (o) => o.id === archive.orderId)
      return dbApi.clone(Object.assign({}, archive, {
        building: order ? order.building : '',
        room: order ? order.room : '',
        faultType: order ? order.faultType : '',
        description: order ? order.description : ''
      }))
    }),

    /** 按工单查留档 */
    byOrder: mock((orderId) =>
      dbApi.clone(DB.repairArchives.find((a) => a.orderId === Number(orderId)) || null)
    )
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { archive: ARCHIVE })
})(window)