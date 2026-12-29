/*!
 * 业主评价 API：星级评分 + 文字；后台统计平均分/满意度；低分触发回访整改
 */
(function (window) {
  'use strict'
  const { mock, BizError, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const now = () => new Date().toISOString()

  const EVALUATION = {
    /** 业主提交评价（仅已完成且未评价） */
    submit: apiFn('/api/evaluation/submit', 'POST', ({ orderId, ownerName, score, content }) => {
      const order = dbApi.findOne('repairOrders', (o) => o.id === Number(orderId))
      if (!order) throw new BizError('工单不存在', 404)
      if (order.status !== 2) throw new BizError('仅已完成的工单可评价', 409)
      if (DB.evaluations.some((e) => e.orderId === order.id)) throw new BizError('该工单已评价', 409)
      score = Number(score)
      if (score < 1 || score > 5) throw new BizError('评分范围 1-5 星', 400)
      const record = {
        id: dbApi.nextId('evaluations'),
        orderId: order.id,
        orderNo: order.orderNo,
        ownerName,
        score,
        content: content || '',
        time: now(),
        followUp: score <= 2,
        followUpNote: score <= 2 ? '低分评价已自动触发回访整改流程，请后勤管理员跟进' : ''
      }
      DB.evaluations.push(record)
      dbApi.commit()
      return dbApi.clone(record)
    }),

    /** 后台评价列表 */
    list: apiGet('/api/evaluation/list', 'GET', ({ minScore, keyword, page = 1, pageSize = 8 } = {}) => {
      let list = DB.evaluations.map((e) => {
        const order = dbApi.findOne('repairOrders', (o) => o.id === e.orderId)
        return Object.assign({}, e, { building: order ? order.building : '', room: order ? order.room : '' })
      })
      list = list.filter((e) => {
        if (minScore !== undefined && minScore !== '' && e.score < Number(minScore)) return false
        if (keyword) {
          const kw = String(keyword).toLowerCase()
          return [e.ownerName, e.content, e.orderNo].some((v) => v && String(v).toLowerCase().includes(kw))
        }
        return true
      })
      list.sort((a, b) => new Date(b.time) - new Date(a.time))
      const total = list.length
      const start = (page - 1) * pageSize
      return { list: dbApi.clone(list.slice(start, start + pageSize)), total }
    }),

    /** 统计：平均分 / 满意度 / 星级分布 / 待回访数 */
    stats: apiGet('/api/evaluation/stats', 'GET', () => {
      const all = DB.evaluations
      const avg = all.length ? all.reduce((s, e) => s + e.score, 0) / all.length : 0
      const satisfied = all.filter((e) => e.score >= 4).length
      const distribution = {}
      ;[1, 2, 3, 4, 5].forEach((s) => { distribution[s] = all.filter((e) => e.score === s).length })
      return {
        total: all.length,
        avg: Math.round(avg * 10) / 10,
        satisfactionRate: all.length ? Math.round((satisfied / all.length) * 100) : 0,
        distribution,
        followUps: all.filter((e) => e.followUp).length
      }
    }),

    /** 后勤回访整改处理 */
    handleFollowUp: apiFn('/api/evaluation/followup', 'POST', ({ id, note }) => {
      const rec = DB.evaluations.find((e) => e.id === Number(id))
      if (!rec) throw new BizError('评价不存在', 404)
      dbApi.update('evaluations', rec.id, { followUp: false, followUpNote: note || '已完成回访整改' })
      return dbApi.clone(rec)
    })
,

    /** 评价申诉（维修人员/后勤） */
    appeal: apiFn('/api/evaluation/appeal', 'POST', () => '申诉已提交'),

    /** 申诉列表 */
    appealList: apiGet('/api/evaluation/appealList', () => ({ list: [] })),

    /** 处理申诉（status: 1受理 / 2驳回） */
    appealHandle: apiFn('/api/evaluation/appealHandle', 'POST', () => '已处理'),

    /** 追加回访记录 */
    followUpAdd: apiFn('/api/evaluation/followupAdd', 'POST', () => '回访记录已保存'),

    /** 查询某评价的回访记录 */
    followUps: apiGet('/api/evaluation/followups', () => [])
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { evaluation: EVALUATION })
})(window)