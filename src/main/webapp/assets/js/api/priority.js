/*!
 * 突发情况优先级管理 API：等级配置（特急/紧急/一般 + 响应时限）、超时预警、规则说明
 */
(function (window) {
  'use strict'
  const { mock, BizError, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const BUILTIN = ['URGENT', 'EMERGENCY', 'NORMAL']

  const PRIORITY = {
    /** 等级列表 */
    levels: apiGet('/api/priority/levels', 'GET', () => dbApi.clone(DB.urgentLevels)),

    /** 更新等级 */
    updateLevel: apiFn('/api/priority/update', 'POST', ({ key, patch }) => {
      const item = DB.urgentLevels.find((l) => l.key === key)
      if (!item) throw new BizError('等级不存在', 404)
      Object.assign(item, patch)
      dbApi.commit()
      return dbApi.clone(item)
    }),

    /** 新增等级 */
    createLevel: apiFn('/api/priority/create', 'POST', (payload) => {
      if (!payload.label) throw new BizError('等级名称不能为空', 400)
      const record = {
        key: 'LV_' + Date.now().toString(36),
        label: payload.label,
        color: payload.color || '#f56c6c',
        responseHours: Number(payload.responseHours) || 4,
        desc: payload.desc || '',
        enabled: payload.enabled !== false
      }
      DB.urgentLevels.push(record)
      dbApi.commit()
      return dbApi.clone(record)
    }),

    /** 删除等级（内置不可删） */
    removeLevel: function (key) {
      if (window.HL.USE_MOCK) {
        return window.HL.mock((k) => {
          if (BUILTIN.includes(k)) throw new BizError('内置等级不允许删除', 400)
          const idx = DB.urgentLevels.findIndex((l) => l.key === k)
          if (idx === -1) throw new BizError('等级不存在', 404)
          DB.urgentLevels.splice(idx, 1)
          dbApi.commit()
          return true
        })(key)
      }
      return window.HL.realRequest('/api/priority/delete', 'POST', { key: key })
    },

    /** 超时未处理的紧急工单（自动升级提醒） */
    overdueAlerts: apiGet('/api/priority/alerts', 'GET', () => {
      const timeNow = Date.now()
      return dbApi.clone(
        DB.repairOrders
          .filter((o) => !o.draft && o.status === 0 && o.priority >= 1)
          .map((o) => {
            const level = DB.urgentLevels.find((l) =>
              (o.priority === 2 && l.key === 'URGENT') || (o.priority === 1 && l.key === 'EMERGENCY')
            )
            const hours = level ? level.responseHours : 4
            const elapsed = (timeNow - new Date(o.createdAt).getTime()) / 3600000
            return Object.assign({}, o, { responseHours: hours, elapsedHours: Math.round(elapsed * 10) / 10, overdue: elapsed > hours })
          })
          .sort((a, b) => b.priority - a.priority || new Date(a.createdAt) - new Date(b.createdAt))
      )
    }),

    /** 规则说明 */
    rules: mock(() => [
      { title: '紧急工单置顶', desc: '列表按「优先级 + 创建时间」复合排序，紧急/特急工单分区置顶并标红展示。' },
      { title: '优先派单', desc: '新提交的突发事件工单进入派单池后自动置顶，后勤管理员优先指派当班维修人员。' },
      { title: '超时升级', desc: '超过响应时限未处理的紧急工单自动升级提醒（黄→红），并通知当班负责人。' },
      { title: '应急联动', desc: '水管爆裂、电梯困人、漏电等按当日排班通知当班维修人员，必要时全员加派。' }
    ])
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { priority: PRIORITY })
})(window)