/*!
 * 仓库与库存 API：物资档案 / 进货记录 / 领用记录 / 库存预警 / 入库出库盘点
 */
(function (window) {
  'use strict'
  const { mock, BizError, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const now = () => new Date().toISOString()

  const WAREHOUSE = {
    /** 物资列表（类别/关键字/仅预警） */
    listItems: apiGet('/api/warehouse/items', 'GET', ({ category, keyword, onlyWarning } = {}) => {
      let list = DB.warehouseItems.filter((it) => {
        if (category && it.category !== category) return false
        if (keyword) {
          const kw = String(keyword).toLowerCase()
          return [it.name, it.code, it.spec].some((v) => v && String(v).toLowerCase().includes(kw))
        }
        return true
      })
      if (onlyWarning) list = list.filter((it) => it.stock <= it.threshold)
      return dbApi.clone(list)
    }),

    /** 物资类别去重 */
    categories: apiGet('/api/warehouse/categories', 'GET', () => [...new Set(DB.warehouseItems.map((i) => i.category))]),

    /** 新增物资 */
    createItem: apiFn('/api/warehouse/save', 'POST', (payload) => {
      if (!payload.name) throw new BizError('物资名称不能为空', 400)
      const item = {
        id: dbApi.nextId('warehouseItems'),
        code: payload.code || 'WT-' + String(DB.warehouseItems.length + 1).padStart(3, '0'),
        name: payload.name,
        category: payload.category || '其他',
        spec: payload.spec || '-',
        unit: payload.unit || '件',
        stock: Number(payload.stock) || 0,
        threshold: Number(payload.threshold) || 0,
        price: Number(payload.price) || 0,
        updatedAt: now()
      }
      DB.warehouseItems.push(item)
      dbApi.commit()
      return dbApi.clone(item)
    }),

    /** 编辑物资档案 */
    updateItem: apiFn('/api/warehouse/save', 'POST', ({ id, payload }) => {
      const item = DB.warehouseItems.find((i) => i.id === Number(id))
      if (!item) throw new BizError('物资不存在', 404)
      Object.assign(item, payload, { updatedAt: now() })
      dbApi.commit()
      return dbApi.clone(item)
    }),

    /** 库存预警 */
    warnings: apiGet('/api/warehouse/warnings', 'GET', () => dbApi.clone(DB.warehouseItems.filter((i) => i.stock <= i.threshold))),

    /** 出入库流水分页 */
    flows: apiGet('/api/warehouse/flows', 'GET', ({ type, keyword, page = 1, pageSize = 10 } = {}) => {
      let list = DB.stockFlows.filter((f) => {
        if (type && f.type !== type) return false
        if (keyword) {
          const kw = String(keyword).toLowerCase()
          return [f.itemName, f.operatorName, f.relatedOrderNo, f.note].some((v) => v && String(v).toLowerCase().includes(kw))
        }
        return true
      })
      list.sort((a, b) => new Date(b.time) - new Date(a.time))
      const total = list.length
      const start = (page - 1) * pageSize
      return { list: dbApi.clone(list.slice(start, start + pageSize)), total }
    }),

    /** 进货入库 */
    stockIn: apiFn('/api/warehouse/stockIn', 'POST', ({ itemId, qty, operatorName, note }) => {
      const item = DB.warehouseItems.find((i) => i.id === Number(itemId))
      if (!item) throw new BizError('物资不存在', 404)
      qty = Number(qty)
      if (qty <= 0) throw new BizError('入库数量必须大于 0', 400)
      item.stock += qty
      item.updatedAt = now()
      DB.stockFlows.push({
        id: dbApi.nextId('stockFlows'), itemId: item.id, itemName: item.name,
        type: 'in', qty, operatorName: operatorName || '后勤管理员',
        relatedOrderNo: '', note: note || '进货入库', time: now()
      })
      dbApi.commit()
      return dbApi.clone(Object.assign({}, item, { changedQty: qty }))
    }),

    /** 领用出库（可关联工单） */
    stockOut: apiFn('/api/warehouse/stockOut', 'POST', ({ itemId, qty, operatorName, relatedOrderNo, note }) => {
      const item = DB.warehouseItems.find((i) => i.id === Number(itemId))
      if (!item) throw new BizError('物资不存在', 404)
      qty = Number(qty)
      if (qty <= 0) throw new BizError('出库数量必须大于 0', 400)
      if (item.stock < qty) throw new BizError(`库存不足：${item.name} 当前仅 ${item.stock}${item.unit}`, 409)
      item.stock -= qty
      item.updatedAt = now()
      DB.stockFlows.push({
        id: dbApi.nextId('stockFlows'), itemId: item.id, itemName: item.name,
        type: 'out', qty: -qty, operatorName: operatorName || '后勤管理员',
        relatedOrderNo: relatedOrderNo || '', note: note || '领用出库', time: now()
      })
      dbApi.commit()
      return dbApi.clone(Object.assign({}, item, { changedQty: qty }))
    }),

    /** 盘点调整（盘盈/盘亏） */
    stockCheck: apiFn('/api/warehouse/stockCheck', 'POST', ({ itemId, actualStock, operatorName, note }) => {
      const item = DB.warehouseItems.find((i) => i.id === Number(itemId))
      if (!item) throw new BizError('物资不存在', 404)
      const diff = Number(actualStock) - item.stock
      if (diff === 0) throw new BizError('盘点数量与账面一致，无需调整', 400)
      item.stock = Number(actualStock)
      item.updatedAt = now()
      DB.stockFlows.push({
        id: dbApi.nextId('stockFlows'), itemId: item.id, itemName: item.name,
        type: 'check', qty: diff, operatorName: operatorName || '后勤管理员',
        relatedOrderNo: '', note: note || (diff > 0 ? '盘点盘盈调整' : '盘点盘亏调整'), time: now()
      })
      dbApi.commit()
      return dbApi.clone(Object.assign({}, item, { changedQty: diff }))
    })
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { warehouse: WAREHOUSE })
})(window)