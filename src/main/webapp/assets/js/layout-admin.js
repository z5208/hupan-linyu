/*!
 * 后台布局：左侧菜单 + 顶栏 动态注入（admin/ worker/ owner 页面）
 * 依赖：页面 HTML 含有 <aside id="hl-sidebar"></aside>、<header id="hl-topbar"></header>
 * 菜单按角色过滤（模拟 Filter 权限控制），当前页高亮，顶栏含用户信息与退出
 */
(function (window) {
  'use strict'
  const esc = window.HL.escapeHtml
  const D = window.HL.DICT
  const rel = window.HL.rel

  /** 角色菜单：dir=所在子目录, file=文件名 */
  const MENU = [
    { dir: 'admin', file: 'dashboard.html', title: '看板统计', icon: 'bi-graph-up-arrow', roles: ['logistics', 'sysadmin'] },
    { dir: 'admin', file: 'orders.html', title: '报修工单', icon: 'bi-journal-text', roles: ['logistics', 'sysadmin'] },
    { dir: 'dispatcher', file: 'workbench.html', title: '接线工单', icon: 'bi-headset', roles: ['dispatcher', 'logistics', 'sysadmin'] },
    { dir: 'worker', file: 'tasks.html', title: '我的任务', icon: 'bi-list-check', roles: ['worker'] },
    { dir: 'admin', file: 'warehouse.html', title: '仓库管理', icon: 'bi-box-seam', roles: ['logistics', 'sysadmin'] },
    { dir: 'admin', file: 'inventory.html', title: '库存管理', icon: 'bi-clipboard-data', roles: ['logistics', 'sysadmin'] },
    { dir: 'admin', file: 'archive.html', title: '维修留档', icon: 'bi-archive', roles: ['logistics', 'sysadmin', 'worker'] },
    { dir: 'admin', file: 'evaluations.html', title: '业主评价', icon: 'bi-stars', roles: ['logistics', 'sysadmin'] },
    { dir: 'admin', file: 'schedule.html', title: '后台排班', icon: 'bi-calendar-week', roles: ['logistics', 'sysadmin'] },
    { dir: 'admin', file: 'priority.html', title: '优先级管理', icon: 'bi-exclamation-octagon', roles: ['logistics', 'sysadmin'] },
    { dir: 'admin', file: 'equipment.html', title: '设备台账', icon: 'bi-cpu', roles: ['logistics', 'sysadmin', 'equipment'] },
    { dir: 'admin', file: 'inspection.html', title: '巡检管理', icon: 'bi-clipboard2-check', roles: ['logistics', 'sysadmin', 'equipment'] },
    { dir: 'admin', file: 'fire.html', title: '消防安全', icon: 'bi-fire', roles: ['logistics', 'sysadmin', 'equipment'] },
    { dir: 'admin', file: 'maintenance.html', title: '维保工单', icon: 'bi-tools', roles: ['logistics', 'sysadmin', 'equipment'] },
    { dir: 'admin', file: 'security.html', title: '保安管理', icon: 'bi-shield-shaded', roles: ['logistics', 'sysadmin'] },
    { dir: 'security', file: 'workbench.html', title: '门岗工作台', icon: 'bi-door-open', roles: ['security', 'logistics', 'sysadmin'] },
    { dir: 'admin', file: 'vehicles.html', title: '车辆出入', icon: 'bi-car-front', roles: ['logistics', 'sysadmin'] },
    { dir: 'admin', file: 'greening.html', title: '绿化养护', icon: 'bi-tree', roles: ['logistics', 'sysadmin'] },
    { dir: 'gardener', file: 'tasks.html', title: '我的养护', icon: 'bi-flower1', roles: ['greening', 'logistics', 'sysadmin'] },
    { dir: 'admin', file: 'owners.html', title: '业主档案', icon: 'bi-people', roles: ['logistics', 'sysadmin', 'dispatcher'] },
    { dir: 'owner', file: 'my-repairs.html', title: '我的报修', icon: 'bi-house-heart', roles: ['owner'] },
    { dir: 'owner', file: 'profile.html', title: '我的档案', icon: 'bi-person-vcard', roles: ['owner'] },
    { dir: 'admin', file: 'staff.html', title: '人员档案', icon: 'bi-person-badge', roles: ['logistics', 'sysadmin', 'dispatcher'] },
    { dir: 'admin', file: 'users.html', title: '系统管理', icon: 'bi-gear', roles: ['sysadmin'] },
    { dir: 'worker', file: 'my-schedule.html', title: '我的排班', icon: 'bi-calendar-check', roles: ['worker'] },
    { dir: 'worker', file: 'inspection.html', title: '我的巡检', icon: 'bi-clipboard2-pulse', roles: ['worker', 'equipment'] },
    { dir: 'admin', file: 'community.html', title: '小区总览', icon: 'bi-buildings', roles: ['logistics', 'sysadmin'] },
    { dir: 'admin', file: 'billing.html', title: '物业收费', icon: 'bi-cash-coin', roles: ['logistics', 'sysadmin'] },
    { dir: 'admin', file: 'renovation.html', title: '装修备案', icon: 'bi-brush', roles: ['logistics', 'sysadmin'] },
    { dir: 'admin', file: 'votes.html', title: '业主议事', icon: 'bi-ui-checks', roles: ['logistics', 'sysadmin'] },
    { dir: 'owner', file: 'billing.html', title: '我的账单', icon: 'bi-receipt', roles: ['owner'] },
    { dir: 'owner', file: 'renovation.html', title: '我的装修', icon: 'bi-house-gear', roles: ['owner'] },
    { dir: 'owner', file: 'votes.html', title: '业主投票', icon: 'bi-check2-square', roles: ['owner'] }
  ]

  const GROUPS = [
    { title: '运营总览', items: ['admin/community.html', 'admin/dashboard.html'] },
    { title: '工单流转', items: ['admin/orders.html', 'dispatcher/workbench.html', 'worker/tasks.html'] },
    { title: '物资管理', items: ['admin/warehouse.html', 'admin/inventory.html'] },
    { title: '归档与反馈', items: ['admin/archive.html', 'admin/evaluations.html'] },
    { title: '调度与应急', items: ['admin/schedule.html', 'admin/priority.html'] },
    { title: '设施设备', items: ['admin/equipment.html', 'admin/inspection.html', 'admin/fire.html', 'admin/maintenance.html'] },
    { title: '安全保卫', items: ['admin/security.html', 'security/workbench.html', 'admin/vehicles.html'] },
    { title: '环境绿化', items: ['admin/greening.html', 'gardener/tasks.html'] },
    { title: '业主服务', items: ['admin/owners.html', 'owner/my-repairs.html', 'owner/profile.html'] },
    { title: '社区治理', items: ['admin/billing.html', 'admin/renovation.html', 'admin/votes.html'] },
    { title: '人员与系统', items: ['admin/staff.html', 'admin/users.html'] },
    { title: '我的社区', items: ['owner/billing.html', 'owner/renovation.html', 'owner/votes.html'] },
    { title: '个人中心', items: ['worker/my-schedule.html', 'worker/inspection.html'] }
  ]

  const keyOf = (m) => `${m.dir}/${m.file}`

  function sidebarHtml(user) {
    const current = location.pathname.split('/').pop() || ''
    const currentDir = location.pathname.split('/').slice(0, -1).pop() || ''
    let html = `<div class="hl-logo"><span class="brand-logo"><i class="bi bi-droplet-half"></i></span> 湖畔林语</div>
      <div class="hl-role-chip">${esc((D.role[user.role] || {}).label || '')}</div>
      <nav class="hl-menu">`
    GROUPS.forEach((g) => {
      const items = g.items.filter((k) => {
        const m = MENU.find((x) => keyOf(x) === k)
        return m && m.roles.includes(user.role)
      })
      if (!items.length) return
      html += `<div class="hl-menu-group">${g.title}</div>`
      items.forEach((k) => {
        const m = MENU.find((x) => keyOf(x) === k)
        const cls = m.file === current && (m.dir === currentDir || (!currentDir && m.dir === 'admin')) ? 'active' : ''
        html += `<a class="hl-menu-item ${cls}" href="${rel(k)}"><i class="bi ${m.icon}"></i><span>${m.title}</span></a>`
      })
    })
    html += `</nav>
      <a class="hl-menu-item hl-menu-item--back" href="${rel('index.html')}"><i class="bi bi-house-door"></i><span>返回门户首页</span></a>`
    return html
  }

  function topbarHtml(user) {
    const pageTitle = document.body ? document.body.getAttribute('data-title') || '' : ''
    const role = D.role[user.role] || { label: '', color: '#64748b' }
    const community = window.HL.store.get('hly_community', null) || {}
    const communityBox = (user.role === 'sysadmin' && (window.HL.__communities || []).length > 1)
      ? `<div class="dropdown d-inline-block me-2">
           <button class="btn btn-sm btn-outline-secondary dropdown-toggle" data-bs-toggle="dropdown">
             <i class="bi bi-buildings me-1"></i>${esc(community.name || '全部小区')}
           </button>
           <ul class="dropdown-menu dropdown-menu-end" id="hl-community-menu"></ul>
         </div>`
      : ''
    return `<div class="hl-topbar-left">
        <span class="hl-page-title">${esc(pageTitle)}</span>
      </div>
      <div class="hl-topbar-right d-flex align-items-center">
        ${communityBox}
        <div class="dropdown me-2">
          <button class="btn btn-sm btn-outline-secondary position-relative" id="hl-msg-bell" data-bs-toggle="dropdown">
            <i class="bi bi-bell"></i>
            <span class="position-absolute top-0 start-100 translate-middle badge rounded-pill bg-danger d-none" id="hl-msg-badge">0</span>
          </button>
          <div class="dropdown-menu dropdown-menu-end p-0" style="width:340px" id="hl-msg-panel">
            <div class="d-flex justify-content-between align-items-center px-3 py-2 border-bottom">
              <b class="small">消息中心</b>
              <a href="javascript:void(0)" class="small" id="hl-msg-readall">全部已读</a>
            </div>
            <div id="hl-msg-list" style="max-height:320px;overflow-y:auto"></div>
          </div>
        </div>
        <span class="hl-user">
          ${window.HL.C.avatar(user.name, role.color)}
          <span class="ms-1 d-none d-md-inline">${esc(user.name)}</span>
          <span class="badge ms-1" style="background:${role.color}">${esc(role.label)}</span>
        </span>
        <a href="javascript:HL.logout()" class="btn btn-sm btn-outline-secondary ms-2"><i class="bi bi-box-arrow-right me-1"></i>退出</a>
      </div>`
  }

  /**
   * 消息跳转目标：按"业务类型 + 当前角色"定位页面，并携带业务 id 供目标页自动打开详情。
   * - 工单类消息：业主/维修人员/后勤分别进入各自工单页，?orderId= 自动展开详情
   * - 评价类消息：后勤进入评价页 ?evaluationId= 自动展开评价详情；维修人员回任务页
   * - 其他：回角色首页
   */
  function messageRoute(m) {
    const user = window.HL.currentUser ? window.HL.currentUser() : null
    if (!user) return window.HL.rel('login.html')
    const role = user.role
    const biz = m.bizType || ''
    const id = m.bizId ? Number(m.bizId) : 0
    if (biz === 'order' && id > 0) {
      if (role === 'owner') return window.HL.rel('owner/my-repairs.html') + '?orderId=' + id
      if (role === 'worker') return window.HL.rel('worker/tasks.html') + '?orderId=' + id
      if (role === 'logistics' || role === 'sysadmin') return window.HL.rel('admin/orders.html') + '?orderId=' + id
    }
    if (biz === 'evaluation' && id > 0) {
      if (role === 'worker') return window.HL.rel('worker/tasks.html')
      if (role === 'logistics' || role === 'sysadmin') return window.HL.rel('admin/evaluations.html') + '?evaluationId=' + id
    }
    if (role === 'owner') return window.HL.rel('owner/my-repairs.html')
    if (role === 'worker') return window.HL.rel('worker/tasks.html')
    if (role === 'logistics') return window.HL.rel('admin/orders.html')
    return window.HL.rel('admin/dashboard.html')
  }

  /** 消息铃铛：拉取未读数与最近消息 */
  function initMessages() {
    if (!window.HL.api || !window.HL.api.message) return
    const badge = document.getElementById('hl-msg-badge')
    const listEl = document.getElementById('hl-msg-list')
    if (!badge) return
    function refreshUnread() {
      window.HL.api.message.unread().then(function (res) {
        const n = (res && res.unread) || 0
        if (n > 0) { badge.textContent = n > 99 ? '99+' : n; badge.classList.remove('d-none') }
        else { badge.classList.add('d-none') }
      }).catch(function () {})
    }
    function loadList() {
      if (!listEl) return
      listEl.innerHTML = '<div class="text-center text-secondary small py-3">加载中…</div>'
      window.HL.api.message.list({ unread: 0, page: 1, pageSize: 10 }).then(function (res) {
        const rows = (res && res.list) || []
        if (!rows.length) { listEl.innerHTML = '<div class="text-center text-secondary small py-3">暂无消息</div>'; return }
        listEl.innerHTML = rows.map(function (m) {
          return '<a href="' + esc(messageRoute({ type: m.type, bizType: m.bizType, bizId: m.bizId })) + '" class="d-block px-3 py-2 border-bottom text-decoration-none hl-msg-item" data-id="' + m.id + '" data-type="' + esc(m.type || '') + '" data-biz="' + esc(m.bizType || '') + '" data-bizid="' + (m.bizId || '') + '">' +
            '<div class="d-flex justify-content-between"><b class="small">' + esc(m.title) + '</b>' +
            (m.readFlag === 0 ? '<span class="badge bg-danger">未读</span>' : '') + '</div>' +
            '<div class="small text-secondary">' + esc(m.content || '') + '</div>' +
            '<div class="small text-secondary">' + window.HL.fmt.ago(m.createdAt) + '</div></a>'
        }).join('')
        listEl.querySelectorAll('.hl-msg-item').forEach(function (el) {
          el.addEventListener('click', function (e) {
            e.preventDefault()
            const id = el.getAttribute('data-id')
            const target = el.getAttribute('href')
            window.HL.api.message.read({ id: id }).catch(function () {})
            if (target && target.indexOf('javascript') !== 0) {
              window.location.href = target
            } else {
              refreshUnread()
            }
          })
        })
      }).catch(function () { listEl.innerHTML = '<div class="text-center text-secondary small py-3">加载失败</div>' })
    }
    const bell = document.getElementById('hl-msg-bell')
    bell && bell.addEventListener('click', function () { loadList(); refreshUnread() })
    const readAll = document.getElementById('hl-msg-readall')
    readAll && readAll.addEventListener('click', function () {
      window.HL.api.message.readAll().then(function () { loadList(); refreshUnread() }).catch(function () {})
    })
    refreshUnread()
    setInterval(refreshUnread, 60000)
  }

  /** 小区切换（仅系统管理员）：拉取可切换小区并绑定菜单 */
  function initCommunity(user) {
    if (user.role !== 'sysadmin' || !window.HL.api.auth) return
    window.HL.api.auth.profile().then(function (res) {
      const list = (res && res.communities) || []
      window.HL.__communities = list
      const menu = document.getElementById('hl-community-menu')
      if (!menu) return
      const current = (res && res.communityId) || 0
      menu.innerHTML = '<li><a class="dropdown-item' + (current === 0 ? ' active' : '') + '" href="javascript:void(0)" data-cid="0">全部小区</a></li>' +
        list.map(function (c) {
          return '<li><a class="dropdown-item' + (c.id === current ? ' active' : '') + '" href="javascript:void(0)" data-cid="' + c.id + '">' + esc(c.name) + '</a></li>'
        }).join('')
      menu.querySelectorAll('[data-cid]').forEach(function (a) {
        a.addEventListener('click', function () {
          const cid = Number(a.getAttribute('data-cid'))
          const name = a.textContent.trim()
          window.HL.api.auth.switchCommunity(cid).then(function () {
            window.HL.store.set('hly_community', { id: cid, name: name })
            window.HL.toast('已切换至：' + name, 'success')
            setTimeout(function () { location.reload() }, 600)
          }).catch(function (err) { window.HL.toast(err.message, 'danger') })
        })
      })
    }).catch(function () {})
  }

  function render() {
    const user = window.HL.currentUser()
    if (!user) return // 守卫已负责跳转
    const sidebarEl = document.getElementById('hl-sidebar')
    if (sidebarEl) sidebarEl.innerHTML = sidebarHtml(user)
    const topbarEl = document.getElementById('hl-topbar')
    if (topbarEl) topbarEl.innerHTML = topbarHtml(user)
    initMessages()
    initCommunity(user)
  }

  window.HL = window.HL || {}
  window.HL.logout = function () {
    window.HL.api.auth.logout().then(() => location.href = window.HL.rel('index.html'))
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', render)
  } else {
    render()
  }
})(window)