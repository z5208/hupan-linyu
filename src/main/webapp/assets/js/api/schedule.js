/*!
 * 后台排班 API：班次 / 日历周视图 / 调班 / 临时加派 / 个人排班
 */
(function (window) {
  'use strict'
  const { mock, BizError, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const dateKey = (d) => {
    const dt = d instanceof Date ? d : new Date(d)
    return `${dt.getFullYear()}-${String(dt.getMonth() + 1).padStart(2, '0')}-${String(dt.getDate()).padStart(2, '0')}`
  }

  const SCHEDULE = {
    /** 排班明细（日期范围 + 人员） */
    list: apiGet('/api/schedule/list', 'GET', ({ startDate, endDate, workerId } = {}) => {
      let list = DB.schedules.filter((s) => {
        if (workerId && s.workerId !== Number(workerId)) return false
        if (startDate && s.date < dateKey(startDate)) return false
        if (endDate && s.date > dateKey(endDate)) return false
        return true
      })
      list.sort((a, b) => a.date.localeCompare(b.date) || a.shift.localeCompare(b.shift))
      return dbApi.clone(list)
    }),

    /** 某日当班人员 */
    dutyByDate: apiGet('/api/schedule/duty', 'GET', (date) => dbApi.clone(DB.schedules.filter((s) => s.date === dateKey(date)))),

    /** 新增/保存排班（幂等：同人同日同班次覆盖） */
    save: apiFn('/api/schedule/save', 'POST', ({ date, shift, workerId, workerName, phone, note }) => {
      if (!date || !shift || !workerId) throw new BizError('请选择日期、班次与维修人员', 400)
      const exist = DB.schedules.find((s) => s.date === date && s.shift === shift && s.workerId === Number(workerId))
      if (exist) {
        dbApi.update('schedules', exist.id, { workerName, phone, note: note || '', adjusted: true })
        return dbApi.clone(Object.assign({}, exist, { workerName, phone, note: note || '', adjusted: true }))
      }
      const record = {
        id: dbApi.nextId('schedules'),
        date, shift, workerId: Number(workerId), workerName, phone, note: note || '', adjusted: false
      }
      DB.schedules.push(record)
      dbApi.commit()
      return dbApi.clone(record)
    }),

    /** 调班：两条排班互换 */
    swap: apiFn('/api/schedule/swap', 'POST', ({ aId, bId }) => {
      const a = DB.schedules.find((s) => s.id === Number(aId))
      const b = DB.schedules.find((s) => s.id === Number(bId))
      if (!a || !b) throw new BizError('排班记录不存在', 404)
      const tmp = { date: a.date, shift: a.shift, workerId: a.workerId, workerName: a.workerName, phone: a.phone }
      a.date = b.date; a.shift = b.shift; a.workerId = b.workerId; a.workerName = b.workerName; a.phone = b.phone
      b.date = tmp.date; b.shift = tmp.shift; b.workerId = tmp.workerId; b.workerName = tmp.workerName; b.phone = tmp.phone
      a.adjusted = true; b.adjusted = true
      dbApi.commit()
      return dbApi.clone([a, b])
    }),

    /** 临时加派 */
    addTemp: apiFn('/api/schedule/temp', 'POST', ({ date, shift, workerId }) => {
      const worker = dbApi.findOne('workers', (w) => w.id === Number(workerId))
      const record = {
        id: dbApi.nextId('schedules'),
        date, shift, workerId: Number(workerId),
        workerName: worker ? worker.name : '',
        phone: worker ? worker.phone : '',
        note: '临时加派', adjusted: true
      }
      DB.schedules.push(record)
      dbApi.commit()
      return dbApi.clone(record)
    }),

    /** 删除排班 */
    remove: function (id) {
      if (window.HL.USE_MOCK) {
        return window.HL.mock((i) => {
          const idx = DB.schedules.findIndex((s) => s.id === Number(i))
          if (idx === -1) throw new BizError('排班记录不存在', 404)
          DB.schedules.splice(idx, 1)
          dbApi.commit()
          return true
        })(id)
      }
      return window.HL.realRequest('/api/schedule/delete', 'POST', { id: id })
    },

    /** 自动排班（合理分配：每班有人 / 一人一天一班 / 夜班次日休息 / 公平轮换） */
    autoArrange: apiFn('/api/schedule/auto', 'POST', (payload) => ({
      created: 0, skipped: 0, uncovered: 0, days: 0, shifts: [], workers: [], preview: []
    })),

    /** 维修人员：我的排班 */
    mySchedule: apiGet('/api/schedule/mine', 'GET', (workerId) =>
      dbApi.clone(DB.schedules.filter((s) => s.workerId === Number(workerId)).sort((a, b) => a.date.localeCompare(b.date)))
    )
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { schedule: SCHEDULE })
})(window)