/*!
 * 游客端布局：顶部导航 + 页脚 动态注入（index.html / guide.html 等公开页）
 * 页面内放置 <div id="hl-front-nav"></div> 与 <div id="hl-front-footer"></div>
 */
(function (window) {
  'use strict'
  const D = window.HL.DICT
  const esc = window.HL.escapeHtml

  function navHtml() {
    const user = window.HL.currentUser()
    const path = location.pathname.split('/').pop() || 'index.html'
    const active = (p) => (path === p ? ' active' : '')
    const loginBox = user
      ? `<li class="nav-item"><a class="nav-link" href="javascript:HL.logout()"><i class="bi bi-box-arrow-right me-1"></i>退出（${esc(user.name)}）</a></li>`
      : `<li class="nav-item"><a class="nav-link" href="login.html">登录</a></li>
         <li class="nav-item"><a class="nav-link btn btn-sm btn-light ms-1 px-3" href="register.html">业主注册</a></li>`

    return `
    <nav class="navbar navbar-expand-lg hl-navbar">
      <div class="container">
        <a class="navbar-brand fw-bold" href="index.html">
          <span class="brand-logo"><i class="bi bi-droplet-half"></i></span>
          湖畔林语 · 智慧后勤管理平台
        </a>
        <button class="navbar-toggler" type="button" data-bs-toggle="collapse" data-bs-target="#hlNav">
          <span class="navbar-toggler-icon"></span>
        </button>
        <div class="collapse navbar-collapse" id="hlNav">
          <ul class="navbar-nav ms-auto align-items-lg-center gap-lg-1">
            <li class="nav-item"><a class="nav-link${active('index.html')}" href="index.html">首页</a></li>
            <li class="nav-item"><a class="nav-link${active('guide.html')}" href="guide.html">报修流程</a></li>
            <li class="nav-item"><a class="nav-link" href="javascript:void(0)" data-bs-toggle="modal" data-bs-target="#hlHotlineModal">服务热线</a></li>
            ${loginBox}
          </ul>
        </div>
      </div>
    </nav>
    <div class="modal fade" id="hlHotlineModal" tabindex="-1">
      <div class="modal-dialog modal-sm">
        <div class="modal-content">
          <div class="modal-header"><h6 class="modal-title">服务热线</h6><button class="btn-close" data-bs-dismiss="modal"></button></div>
          <div class="modal-body">
            <div class="mb-2"><i class="bi bi-telephone text-primary me-2"></i>报修热线：<b>${D.hotline}</b></div>
            <div class="text-danger"><i class="bi bi-exclamation-triangle-fill me-2"></i>应急热线（水管爆裂/电梯困人/漏电）：<b>${D.emergencyHotline}</b></div>
          </div>
        </div>
      </div>
    </div>`
  }

  const footerHtml = () => `
  <footer class="hl-footer">
    <div class="container">
      <div class="row g-3">
        <div class="col-md-6">
          <div class="fw-bold mb-1"><span class="brand-logo small"><i class="bi bi-droplet-half"></i></span> 湖畔林语后勤管理平台</div>
          <div class="text-secondary small">报修工单 · 设备巡检 · 消防安全 · 保安巡逻 · 车辆出入 · 绿化养护 · 业主档案 · 智能排班</div>
        </div>
        <div class="col-md-3">
          <div class="small fw-bold mb-1">服务热线</div>
          <div class="small">报修：${D.hotline}</div>
          <div class="small text-danger">应急：${D.emergencyHotline}</div>
        </div>
        <div class="col-md-3">
          <div class="small fw-bold mb-1">值班时间</div>
          <div class="small">早班 08:00-16:00</div>
          <div class="small">晚班 16:00-00:00 · 夜班 00:00-08:00</div>
        </div>
      </div>
      <hr class="my-3">
      <div class="small text-center text-secondary">九江学院《Java Web开发》课程设计 · 维修组 · 2026 © 湖畔林语后勤管理平台（前端演示版，数据为 Mock）</div>
    </div>
  </footer>`

  function render() {
    const navEl = document.getElementById('hl-front-nav')
    if (navEl) navEl.innerHTML = navHtml()
    const footerEl = document.getElementById('hl-front-footer')
    if (footerEl) footerEl.innerHTML = footerHtml()
  }

  window.HL = window.HL || {}
  window.HL.logout = function () {
    window.HL.api.auth.logout().then(() => location.href = 'index.html')
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', render)
  } else {
    render()
  }
})(window)