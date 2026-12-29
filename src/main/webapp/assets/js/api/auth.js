/*!
 * 认证与账号 API：验证码 / 登录 / 注册 / 登出 / 当前用户 / 切换小区 / 修改密码
 * 双模式：
 * - USE_MOCK=true  （纯前端演示）：内存用户表 + localStorage 模拟 Session
 * - USE_MOCK=false （后端模式）：/api/auth/* 接口 + Session 判定键 "user"；
 *   登录成功同步写 localStorage（hly_token/hly_user）供前端 guard.js 同步拦截，
 *   权威校验在后端 AuthFilter（会话、CSRF）与 Servlet（requireRole）。
 */
(function (window) {
  'use strict'
  const { mock, BizError, realRequest, USE_MOCK } = window.HL
  const dbApi = window.HL.db
  const store = window.HL.store

  const AUTH = {
    /** 获取验证码（数学题）：{question} */
    captcha: function () {
      if (USE_MOCK) {
        const a = 1 + Math.floor(Math.random() * 9)
        const b = 1 + Math.floor(Math.random() * 9)
        window.__mockCaptcha = String(a + b)
        return Promise.resolve({ question: a + ' + ' + b + ' = ?' })
      }
      return realRequest('/api/auth/captcha', 'GET', {})
    },

    /** 登录：Mock 校验内存用户；后端模式调用 /api/auth/login 并同步本地登录态 */
    login: async function ({ username, password, captcha }) {
      if (USE_MOCK) {
        const user = window.HL.DB.users.find((u) => u.username === username && u.password === password)
        if (!user) throw new BizError('用户名或密码错误', 401)
        if (!user.enabled) throw new BizError('账号已被停用，请联系系统管理员', 403)
        if (window.__mockCaptcha && String(captcha).trim() !== window.__mockCaptcha) {
          throw new BizError('验证码错误', 400)
        }
        const token = 'mock_' + user.id + '_' + Date.now().toString(36)
        store.set('hly_token', token)
        store.set('hly_user', window.HL.db.clone(user))
        return { user: window.HL.db.clone(user), communityId: 1, communities: [] }
      }
      const data = await realRequest('/api/auth/login', 'POST', { username, password, captcha })
      store.set('hly_token', 'sess_' + data.user.id + '_' + Date.now().toString(36))
      store.set('hly_user', data.user)
      return data
    },

    /** 注册业主账号 */
    register: function ({ username, password, name, phone, building, room }) {
      if (USE_MOCK) {
        return mock(() => {
          if (!username || !password) throw new BizError('用户名与密码不能为空', 400)
          if (window.HL.DB.users.some((u) => u.username === username)) throw new BizError('该用户名已被注册', 409)
          const now = new Date().toISOString()
          const user = { id: dbApi.nextId('users'), username, password, name, phone, role: 'owner', enabled: true, createdAt: now }
          window.HL.DB.users.push(user)
          window.HL.DB.owners.push({
            id: dbApi.nextId('owners'), userId: user.id, name, phone, building, room, registeredAt: now
          })
          dbApi.commit()
          return { userId: user.id, name }
        })()
      }
      return realRequest('/api/auth/register', 'POST', { username, password, name, phone, building, room })
    },

    /** 登出：清本地登录态（后端 Session 由 /api/auth/logout 失效） */
    logout: async function () {
      if (USE_MOCK) {
        store.remove('hly_token')
        store.remove('hly_user')
        return true
      }
      try {
        await realRequest('/api/auth/logout', 'POST', {})
      } catch (e) { /* 会话可能已失效，忽略 */ }
      store.remove('hly_token')
      store.remove('hly_user')
      return true
    },

    /** 恢复当前登录态（后端模式以本地缓存 + 后端 Filter 为双重校验） */
    current() {
      const token = store.get('hly_token')
      if (!token) return null
      const user = store.get('hly_user')
      if (!user) return null
      if (!USE_MOCK) {
        return user
      }
      const fresh = dbApi.findOne('users', (u) => u.id === user.id)
      if (!fresh || !fresh.enabled) {
        store.remove('hly_token')
        store.remove('hly_user')
        return null
      }
      return fresh
    },

    /** 演示账号（登录页一键填充） */
    demoAccounts: () => window.HL.DEMO_ACCOUNTS,

    /**
     * 当前登录用户的完整资料（含角色档案、可切换小区、CSRF 令牌）：
     * 后端模式返回 {user, owner?, worker?, communityId, communities, csrfToken}
     */
    profile: function () {
      if (USE_MOCK) {
        const u = AUTH.current()
        if (!u) return Promise.reject(new BizError('未登录', 401))
        const res = { user: u, communityId: 1, communities: [] }
        if (u.role === 'owner') res.owner = dbApi.findOne('owners', (o) => o.userId === u.id)
        if (u.role === 'worker') res.worker = dbApi.findOne('workers', (w) => w.userId === u.id)
        return Promise.resolve(res)
      }
      return realRequest('/api/auth/current', 'GET', {})
    },

    /** 切换小区（系统管理员） */
    switchCommunity: function (communityId) {
      if (USE_MOCK) return Promise.resolve('已切换')
      return realRequest('/api/auth/switch-community', 'POST', { communityId })
    },

    /** 修改密码 */
    changePassword: function (oldPassword, newPassword) {
      if (USE_MOCK) return Promise.resolve('密码已修改')
      return realRequest('/api/auth/change-password', 'POST', { oldPassword, newPassword })
    }
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { auth: AUTH })

  /** 全局快捷：当前登录用户 */
  window.HL.currentUser = function () {
    return AUTH.current()
  }
})(window)