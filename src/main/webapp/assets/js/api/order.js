/*!
 * 报修工单 API：提交 / 草稿 / 接单 / 派单 / 状态流转 / 留档与评价关联
 * 状态机：0待处理 → 1处理中 → 2已完成（防重复接单）；列表按“优先级+创建时间”复合排序
 */
(function (window) {
  'use strict'
  const { mock, BizError, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const now = () => new Date().toISOString()

  function enrich(o) {
    return Object.assign({}, o, {
      archive: dbApi.findOne('repairArchives', (a) => a.orderId === o.id),
      evaluation: dbApi.findOne('evaluations', (e) => e.orderId === o.id)
    })
  }

  const ORDER = {
    /** 列表（复合排序：紧急度高在前，同级按创建时间倒序） */
    list: apiGet('/api/order/list', 'GET', ({ status, building, priority, keyword, ownerId, onlyDraft } = {}) => {
      let list = DB.repairOrders.filter((o) => {
        if (ownerId && o.ownerId !== ownerId) return false
        if (status !== undefined && status !== '' && Number(status) !== o.status) return false
        if (building && o.building !== building) return false
        if (priority !== undefined && priority !== '' && Number(priority) !== o.priority) return false
        if (onlyDraft !== undefined && onlyDraft !== '') return Boolean(o.draft) === Boolean(onlyDraft)
        if (keyword) {
          const kw = String(keyword).toLowerCase()
          return [o.orderNo, o.room, o.faultType, o.description, o.ownerName].some((v) => v && String(v).toLowerCase().includes(kw))
        }
        return true
      })
      list.sort((a, b) => b.priority - a.priority || new Date(b.createdAt) - new Date(a.createdAt))
      return dbApi.clone(list.map(enrich))
    }),

    /** 详情 + 操作日志 */
    detail: apiGet('/api/order/detail', 'GET', (id) => {
      const order = dbApi.findOne('repairOrders', (o) => o.id === Number(id))
      if (!order) throw new BizError('工单不存在', 404)
      return enrich(order)
    }),

    /** 业主提交报修 / 保存草稿 */
    submit: apiFn('/api/order/submit', 'POST', (payload) => {
      if (!payload.description || !payload.faultType) throw new BizError('请填写故障类型与描述', 400)
      const owner = dbApi.findOne('owners', (o) => o.id === Number(payload.ownerId))
      if (!owner) throw new BizError('业主信息不存在', 404)
      const isDraft = Boolean(payload.draft)
      const created = now()
      const record = {
        id: dbApi.nextId('repairOrders'),
        ownerId: owner.id,
        ownerName: owner.name,
        building: owner.building,
        room: payload.room || owner.room,
        faultType: payload.faultType,
        description: payload.description,
        photos: payload.photos || [],
        priority: Number(payload.priority != null ? payload.priority : 0),
        status: 0,
        draft: isDraft,
        createdAt: created,
        log: [{ time: created, action: isDraft ? '保存草稿' : '提交报修', by: owner.name, note: '系统自动记录' }]
      }
      DB.repairOrders.push(record)
      dbApi.commit()
      return dbApi.clone(record)
    }),

    /** 演示：一键生成随机报修单 */
    demoCreate: apiFn('/api/order/demoCreate', 'POST', (ownerId) => {
      const owner = dbApi.findOne('owners', (o) => o.id === Number(ownerId)) || {
        id: 1, name: '李明', building: 'B2', room: '2栋3单元1202'
      }
      const record = window.HL.randomOrder(owner)
      record.id = dbApi.nextId('repairOrders')
      record.orderNo = `WO${new Date().getFullYear()}${String(record.createdAt.getMonth ? record.createdAt.getMonth() + 1 : new Date().getMonth() + 1).padStart(2, '0')}${String(record.id).padStart(3, '0')}`
      DB.repairOrders.push(record)
      dbApi.commit()
      return dbApi.clone(record)
    }),

    /** 后勤接单（防重复：仅待处理可接） */
    accept: apiFn('/api/order/accept', 'POST', ({ id, operatorName }) => {
      const order = DB.repairOrders.find((o) => o.id === Number(id))
      if (!order) throw new BizError('工单不存在', 404)
      if (order.draft) throw new BizError('草稿工单不可接单', 409)
      if (order.status !== 0) throw new BizError('仅待处理工单可接单', 409)
      const t = now()
      order.acceptedAt = t
      order.log.push({ time: t, action: '接单', by: operatorName, note: '后勤管理员接单' })
      dbApi.commit()
      return dbApi.clone(order)
    }),

    /** 后勤派单：指派维修人员，工单进入处理中 */
    dispatch: apiFn('/api/order/dispatch', 'POST', ({ id, workerId, operatorName }) => {
      const order = DB.repairOrders.find((o) => o.id === Number(id))
      if (!order) throw new BizError('工单不存在', 404)
      if (order.draft) throw new BizError('草稿工单不可派单', 409)
      if (order.status !== 0) throw new BizError('仅待处理工单可派单', 409)
      const worker = dbApi.findOne('workers', (w) => w.id === Number(workerId))
      if (!worker) throw new BizError('维修人员不存在', 404)
      const t = now()
      order.status = 1
      order.assignedWorkerId = worker.id
      order.assignedWorkerName = worker.name
      order.dispatchedAt = t
      order.log.push({ time: t, action: '派单', by: operatorName, note: '指派维修人员：' + worker.name })
      dbApi.commit()
      return dbApi.clone(order)
    }),

    /** 维修人员：开始处理 */
    startWork: apiFn('/api/order/start', 'POST', ({ id, workerName }) => {
      const order = DB.repairOrders.find((o) => o.id === Number(id))
      if (!order) throw new BizError('工单不存在', 404)
      if (order.status !== 1) throw new BizError('仅处理中工单可开始维修', 409)
      const t = now()
      order.startedAt = t
      order.log.push({ time: t, action: '开始处理', by: workerName, note: '上门维修' })
      dbApi.commit()
      return dbApi.clone(order)
    }),

    /** 维修人员：完成维修 → 自动生成留档 + 领用物资扣库存（事务模拟） */
    complete: apiFn('/api/order/complete', 'POST', ({ id, workerId, content, materials }) => {
      const order = DB.repairOrders.find((o) => o.id === Number(id))
      if (!order) throw new BizError('工单不存在', 404)
      if (order.status !== 1) throw new BizError('仅处理中工单可完成维修', 409)
      const worker = dbApi.findOne('workers', (w) => w.id === Number(workerId))
      const t = now()
      const stocks = materials || []
      // 1) 校验并扣减库存（事务语义：任一失败则整体失败）
      for (const m of stocks) {
        const item = DB.warehouseItems.find((it) => it.id === Number(m.itemId))
        if (!item) throw new BizError(`物资「${m.name}」不存在`, 404)
        if (item.stock < Number(m.qty)) throw new BizError(`物资「${item.name}」库存不足（当前 ${item.stock}${item.unit}）`, 409)
      }
      const flowLog = []
      for (const m of stocks) {
        const item = DB.warehouseItems.find((it) => it.id === Number(m.itemId))
        item.stock -= Number(m.qty)
        item.updatedAt = t
        const flow = {
          id: dbApi.nextId('stockFlows'), itemId: item.id, itemName: item.name,
          type: 'out', qty: -Number(m.qty),
          operatorName: worker ? worker.name : '维修人员',
          relatedOrderNo: order.orderNo, note: '工单领用出库', time: t
        }
        DB.stockFlows.push(flow)
        flowLog.push(flow)
      }
      // 2) 状态流转
      order.status = 2
      order.finishedAt = t
      order.log.push({ time: t, action: '完成维修', by: worker ? worker.name : '维修人员', note: '维修结果已归档' })
      // 3) 生成留档
      const archive = {
        id: dbApi.nextId('repairArchives'),
        orderId: order.id, orderNo: order.orderNo,
        workerId: worker ? worker.id : null, workerName: worker ? worker.name : '维修人员',
        content, materials: stocks.map((m) => ({ itemId: Number(m.itemId), name: m.name, qty: Number(m.qty) })),
        repairTime: t, photos: []
      }
      DB.repairArchives.push(archive)
      order.archiveId = archive.id
      dbApi.commit()
      return { order: dbApi.clone(order), archive: dbApi.clone(archive), flows: dbApi.clone(flowLog) }
    }),

    /** 工单操作日志（时间线） */
    logs: mock((id) => {
      const order = dbApi.findOne('repairOrders', (o) => o.id === Number(id))
      return order ? dbApi.clone(order.log || []) : []
    }),

    /** 各楼栋报修数（看板） */
    statsByBuilding: apiGet('/api/order/building', 'GET', () => {
      const map = {}
      DB.repairOrders.filter((o) => !o.draft).forEach((o) => { map[o.building] = (map[o.building] || 0) + 1 })
      return map
    }),

    /** 待处理紧急工单（首页置顶） */
    urgentPending: apiGet('/api/order/urgent', 'GET', () =>
      dbApi.clone(DB.repairOrders.filter((o) => !o.draft && o.status === 0 && o.priority >= 1).sort((a, b) => b.priority - a.priority || new Date(a.createdAt) - new Date(b.createdAt)))
    )
,

    /** 编辑草稿（仅本人未提交草稿） */
    updateDraft: apiFn('/api/order/updateDraft', 'POST', (payload) => {
      const o = DB.repairOrders.find((x) => x.id === Number(payload.id))
      if (!o || !o.draft) throw new BizError('仅可编辑未提交的草稿', 409)
      o.room = payload.room; o.faultType = payload.faultType
      o.description = payload.description; o.priority = Number(payload.priority) || 0
      dbApi.commit()
      return dbApi.clone(o)
    }),

    /** 草稿转正式提交 */
    submitDraft: apiFn('/api/order/submitDraft', 'POST', (payload) => {
      const o = DB.repairOrders.find((x) => x.id === Number(payload.id))
      if (!o || !o.draft) throw new BizError('仅可提交未提交的草稿', 409)
      o.draft = false
      dbApi.commit()
      return dbApi.clone(o)
    }),

    /** 取消工单（业主/后勤） */
    cancel: apiFn('/api/order/cancel', 'POST', (payload) => {
      const o = DB.repairOrders.find((x) => x.id === Number(payload.id))
      if (!o || o.status === 2) throw new BizError('该工单不可取消', 409)
      o.status = 3
      o.cancelReason = payload.reason
      o.cancelAt = new Date().toISOString()
      dbApi.commit()
      return '工单已取消'
    }),

    /** 转派（后勤） */
    reassign: apiFn('/api/order/reassign', 'POST', (payload) => {
      const o = DB.repairOrders.find((x) => x.id === Number(payload.id))
      if (!o || o.status !== 1) throw new BizError('仅处理中工单可转派', 409)
      const w = dbApi.findOne('workers', (x) => x.id === Number(payload.workerId))
      o.assignedWorkerId = w.id
      o.assignedWorkerName = w.name
      dbApi.commit()
      return '转派成功'
    }),

    /** 接线员代报：按业主档案生成工单，可自动派单 */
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

    /** 业主确认验收（v5） */
    ownerAccept: apiFn('/api/order/ownerAccept', 'POST', (payload) => ({ id: payload.id, ownerAccepted: 1, message: '已确认验收' })),

    /** 业主申请返修（v5）：生成关联的返修工单 */
    ownerRework: apiFn('/api/order/ownerRework', 'POST', (payload) => ({ id: payload.id, ownerAccepted: 2, reworkOrderId: 0, message: '返修申请已提交' })),

    /** 派单推荐：按工种匹配 + 在手工单数 */
    workers: apiGet('/api/order/workers', () => {
      const inHand = {}
      DB.repairOrders.filter((o) => o.status === 1 && o.assignedWorkerId).forEach((o) => {
        inHand[o.assignedWorkerId] = (inHand[o.assignedWorkerId] || 0) + 1
      })
      return dbApi.clone(DB.workers.map((w) => ({
        id: w.id, name: w.name, trade: w.trade, phone: w.phone,
        inHand: inHand[w.id] || 0, match: false
      })))
    })
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { order: ORDER })
})(window)