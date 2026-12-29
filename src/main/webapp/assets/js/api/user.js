/*!
 * 系统管理 API（系统管理员）：用户 / 角色 / 基础数据（楼栋字典）
 */
(function (window) {
  'use strict'
  const { mock, BizError, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const now = () => new Date().toISOString()

  const USER = {
    /** 用户列表 */
    list: apiGet('/api/user/list', 'GET', ({ role, keyword } = {}) => {
      let list = DB.users
        .filter((u) => {
          if (role && u.role !== role) return false
          if (keyword) {
            const kw = String(keyword).toLowerCase()
            return [u.username, u.name, u.phone].some((v) => v && String(v).toLowerCase().includes(kw))
          }
          return true
        })
        .map((u) => Object.assign({}, u, { password: undefined }))
      list.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt))
      return dbApi.clone(list)
    }),

    /** 新增用户（可创建任意角色） */
    create: apiFn('/api/user/create', 'POST', (payload) => {
      if (!payload.username || !payload.password) throw new BizError('用户名与密码不能为空', 400)
      if (DB.users.some((u) => u.username === payload.username)) throw new BizError('用户名已存在', 409)
      const roles = Object.keys(window.HL.DICT.role)
      if (!roles.includes(payload.role)) throw new BizError('角色不合法', 400)
      const user = {
        id: dbApi.nextId('users'),
        username: payload.username,
        password: payload.password,
        name: payload.name,
        phone: payload.phone || '',
        role: payload.role,
        enabled: payload.enabled !== false,
        createdAt: now()
      }
      DB.users.push(user)
      if (payload.role === 'worker') {
        DB.workers.push({
          id: DB.workers.length + 1, userId: user.id, name: user.name,
          trade: payload.trade || '综合维修', phone: user.phone, skillLevel: payload.skillLevel || '中级工'
        })
      }
      if (payload.role === 'owner') {
        DB.owners.push({
          id: DB.owners.length + 1, userId: user.id, name: user.name, phone: user.phone,
          building: payload.building || 'B1', room: payload.room || '待分配', registeredAt: now()
        })
      }
      dbApi.commit()
      return dbApi.clone(user)
    }),

    /** 编辑用户 */
    update: apiFn('/api/user/update', 'POST', ({ id, payload }) => {
      const user = DB.users.find((u) => u.id === Number(id))
      if (!user) throw new BizError('用户不存在', 404)
      const patch = {
        name: payload.name, phone: payload.phone, role: payload.role, enabled: payload.enabled
      }
      if (payload.password) patch.password = payload.password
      dbApi.update('users', user.id, patch)
      return dbApi.clone(user)
    }),

    /** 重置密码 */
    resetPassword: apiFn('/api/user/reset', 'POST', ({ id, newPassword }) => {
      const user = DB.users.find((u) => u.id === Number(id))
      if (!user) throw new BizError('用户不存在', 404)
      dbApi.update('users', id, { password: newPassword || '123456' })
      return true
    }),

    /** 启用/停用 */
    toggleEnabled: apiFn('/api/user/toggle', 'POST', (id) => {
      const user = DB.users.find((u) => u.id === Number(id))
      if (!user) throw new BizError('用户不存在', 404)
      if (user.role === 'sysadmin' && user.enabled) throw new BizError('不能停用系统管理员', 400)
      dbApi.update('users', user.id, { enabled: !user.enabled })
      return dbApi.clone(user)
    }),

    /** 公告列表 */
    noticeList: apiGet('/api/user/noticeList', () =>
      dbApi.clone(DB.notices.slice().sort((a, b) => (b.top - a.top) || b.time.localeCompare(a.time)))
    ),

    /** 发布公告 */
    noticeCreate: apiFn('/api/user/noticeCreate', 'POST', (payload) => {
      if (!payload.title || !payload.content) throw new BizError('请填写标题与内容', 400)
      const record = {
        id: dbApi.nextId('notices'), title: payload.title, content: payload.content,
        top: payload.top ? 1 : 0, time: new Date().toISOString()
      }
      DB.notices.unshift(record)
      dbApi.commit()
      return { id: record.id, message: '公告已发布' }
    }),

    /** 删除公告 */
    noticeDelete: function (id) {
      if (window.HL.USE_MOCK) {
        return window.HL.mock((i) => {
          dbApi.remove('notices', Number(i))
          return '公告已删除'
        })(id)
      }
      return window.HL.realRequest('/api/user/noticeDelete', 'POST', { id: id })
    }
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { user: USER })
})(window)