/*!
 * 页面守卫（模拟 Servlet Filter 统一鉴权）
 * 页面在 <body data-roles="logistics,sysadmin"> 声明允许角色；
 * 未登录 → 跳登录页（带返回地址）；角色不符 → 跳 403。
 */
(function (window) {
  'use strict'

  const TOKEN_KEY = 'hly_token'

  function currentPageRoles() {
    const roles = document.body ? document.body.getAttribute('data-roles') : null
    if (!roles) return null // 公开页面
    return roles.split(',').map((s) => s.trim()).filter(Boolean)
  }

  function guard() {
    const allowed = currentPageRoles()
    if (!allowed) return true

    const user = window.HL.currentUser()
    if (!user) {
      const target = encodeURIComponent(location.pathname + location.search)
      location.replace(window.HL.rel('login.html') + '?redirect=' + target)
      return false
    }
    if (!allowed.includes(user.role)) {
      location.replace(window.HL.rel('403.html'))
      return false
    }
    return true
  }

  /** 角色落地页映射（登录成功后跳转，参数为相对根目录路径） */
  const ROLE_HOME = {
    sysadmin: 'admin/users.html',
    logistics: 'admin/orders.html',
    worker: 'worker/tasks.html',
    dispatcher: 'dispatcher/workbench.html',
    security: 'security/workbench.html',
    greening: 'gardener/tasks.html',
    equipment: 'admin/equipment.html',
    owner: 'owner/my-repairs.html'
  }
  function homeOf(role) {
    return ROLE_HOME[role] || 'index.html'
  }

  window.HL = window.HL || {}
  Object.assign(window.HL, { guard, homeOf, TOKEN_KEY })

  // 自动执行（公开页面 data-roles 为空即跳过）
  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', () => guard())
  } else {
    guard()
  }
})(window)