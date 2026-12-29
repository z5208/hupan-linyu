/*!
 * 小区平面图（数据驱动内联 SVG）：
 * - 35 栋住宅楼坐标来自 DICT.buildings（x/y/w/h/zone），新增楼栋无需改绘图代码
 * - 悬停高亮 + 显示楼号与户数；点击弹出楼栋信息卡（责任维修人员 / 报修数 / 快捷入口）
 * - 图例可切换显示：楼栋 / 公共设施 / 消防通道 / 停车区域；支持缩放与复位
 * - 依赖：window.HL.DICT.buildings、window.HL.escapeHtml、window.HL.rel、window.HL.currentUser
 */
(function (window) {
  'use strict'
  var esc = window.HL.escapeHtml

  /** 公共设施与景观（地图固定元素；与楼栋坐标同坐标系 1200×700） */
  var FACILITIES = [
    { type: 'gate', label: '北门', icon: 'bi-door-closed', x: 690, y: 8, w: 116, h: 44 },
    { type: 'gate', label: '南门 · 主入口', icon: 'bi-door-open', x: 542, y: 636, w: 116, h: 48 },
    { type: 'garage', label: '地下车库入口', icon: 'bi-car-front', x: 76, y: 490, w: 150, h: 42 },
    { type: 'utility', label: '配电房', icon: 'bi-lightning-charge', x: 256, y: 490, w: 114, h: 42 },
    { type: 'utility', label: '消防泵房', icon: 'bi-fire', x: 396, y: 490, w: 114, h: 42 },
    { type: 'green', label: '中心花园', icon: 'bi-tree', x: 600, y: 490, w: 190, h: 42 },
    { type: 'service', label: '物业服务中心', icon: 'bi-building', x: 900, y: 490, w: 170, h: 42 }
  ]

  var ZONE_COLORS = {
    A: { fill: '#0e7490', light: '#e0f2fe' },
    B: { fill: '#0f766e', light: '#ccfbf1' },
    C: { fill: '#15803d', light: '#dcfce7' }
  }

  function svgEl(tag, attrs) {
    var s = '<' + tag
    Object.keys(attrs || {}).forEach(function (k) { s += ' ' + k + '="' + String(attrs[k]).replace(/"/g, '&quot;') + '"' })
    return s + '>'
  }

  function householdsOf(b) {
    // 户数估算：单元数 × 楼层 × 每层 2 户
    return (b.units || 0) * (b.floors || 0) * 2
  }

  function render(container, buildings, stats, opts) {
    if (!container || !buildings || !buildings.length) return
    opts = opts || {}
    stats = stats || {}
    var hidden = {}
    var zoom = { x: -56, y: 0, w: 1256, h: 700 }
    var currentB = null

    var bHtml = buildings.map(function (b) {
      var z = ZONE_COLORS[b.zone ? b.zone.charAt(0) : 'A'] || ZONE_COLORS.A
      var hh = householdsOf(b)
      var st = stats[b.id] || {}
      var sub = b.id + ' · ' + (b.units || 0) + '个单元'
      return '<g class="map-bld" data-b="' + b.id + '" transform="translate(' + b.x + ',' + b.y + ')" role="button" tabindex="0" aria-label="' + esc(b.name + '，' + hh + '户') + '">' +
        '<rect class="map-bld-shadow" x="2" y="4" width="' + b.w + '" height="' + b.h + '" rx="10" fill="rgba(15,23,42,.12)"></rect>' +
        '<rect class="map-bld-rect" width="' + b.w + '" height="' + b.h + '" rx="10" fill="' + z.fill + '"></rect>' +
        '<rect class="map-bld-top" width="' + b.w + '" height="18" rx="10" fill="rgba(255,255,255,.16)"></rect>' +
        '<text class="map-bld-name" x="' + (b.w / 2) + '" y="30" text-anchor="middle">' + esc(b.name) + '</text>' +
        '<text class="map-bld-sub" x="' + (b.w / 2) + '" y="47" text-anchor="middle">' + esc(sub) + '</text>' +
        (st.pending ? '<circle class="map-bld-dot" cx="' + (b.w - 9) + '" cy="9" r="6" fill="#f97316" stroke="#fff" stroke-width="2"></circle>' : '') +
        '</g>'
    }).join('')

    var facHtml = FACILITIES.map(function (f) {
      var fill = f.type === 'green' ? '#bbf7d0' : f.type === 'gate' ? '#fde68a' : f.type === 'garage' ? '#bae6fd' : f.type === 'service' ? '#ddd6fe' : '#fed7aa'
      var stroke = f.type === 'green' ? '#4ade80' : f.type === 'gate' ? '#f59e0b' : f.type === 'garage' ? '#38bdf8' : f.type === 'service' ? '#8b5cf6' : '#fb923c'
      var tc = f.type === 'gate' ? '#78350f' : '#334155'
      return '<g class="map-fac map-fac-' + f.type + '" data-fac="' + esc(f.label) + '">' +
        '<rect x="' + f.x + '" y="' + f.y + '" width="' + f.w + '" height="' + f.h + '" rx="9" fill="' + fill + '" stroke="' + stroke + '" stroke-width="1.6"></rect>' +
        '<text x="' + (f.x + f.w / 2) + '" y="' + (f.y + f.h / 2 + 5) + '" text-anchor="middle" class="map-fac-text" fill="' + tc + '">' + esc(f.label) + '</text>' +
        '</g>'
    }).join('')

    var svg = '<svg class="hl-sitemap-svg" viewBox="-56 0 1256 700" role="img" aria-label="湖畔林语小区平面图，共 ' + buildings.length + ' 栋住宅楼">' +
      '<defs>' +
      '<pattern id="map-lawn" width="16" height="16" patternUnits="userSpaceOnUse"><rect width="16" height="16" fill="#e9f7ee"></rect><circle cx="4" cy="4" r="1.2" fill="#86efac"></circle><circle cx="12" cy="12" r="1.2" fill="#86efac"></circle></pattern>' +
      '<linearGradient id="map-road" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#e2e8f0"></stop><stop offset="1" stop-color="#cbd5e1"></stop></linearGradient>' +
      '<filter id="map-soft" x="-10%" y="-10%" width="120%" height="120%"><feDropShadow dx="0" dy="2" stdDeviation="3" flood-color="#0f172a" flood-opacity=".15"></feDropShadow></filter>' +
      '</defs>' +
      // 底图
      '<rect x="0" y="0" width="1200" height="700" rx="18" fill="url(#map-lawn)"></rect>' +
      // 草坪装饰（楼间绿化带）
      '<g opacity=".85">' +
      '<rect x="34" y="162" width="352" height="30" rx="15" fill="#d1fae5"></rect>' +
      '<rect x="460" y="162" width="346" height="30" rx="15" fill="#d1fae5"></rect>' +
      '<rect x="860" y="162" width="316" height="30" rx="15" fill="#d1fae5"></rect>' +
      '<rect x="34" y="374" width="352" height="30" rx="15" fill="#d1fae5"></rect>' +
      '<rect x="460" y="374" width="346" height="30" rx="15" fill="#d1fae5"></rect>' +
      '<rect x="860" y="374" width="316" height="30" rx="15" fill="#d1fae5"></rect>' +
      '<circle cx="70" cy="177" r="9" fill="#4ade80"></circle><circle cx="108" cy="177" r="7" fill="#22c55e"></circle><circle cx="146" cy="177" r="9" fill="#4ade80"></circle><circle cx="184" cy="177" r="7" fill="#22c55e"></circle>' +
      '<circle cx="500" cy="389" r="9" fill="#4ade80"></circle><circle cx="538" cy="389" r="7" fill="#22c55e"></circle><circle cx="576" cy="389" r="9" fill="#4ade80"></circle>' +
      '<circle cx="900" cy="177" r="9" fill="#4ade80"></circle><circle cx="938" cy="177" r="7" fill="#22c55e"></circle><circle cx="976" cy="177" r="9" fill="#4ade80"></circle>' +
      '</g>' +
      // 道路
      '<g class="map-roads">' +
      '<rect x="0" y="58" width="1200" height="32" fill="url(#map-road)"></rect>' +
      '<rect x="0" y="592" width="1200" height="40" fill="url(#map-road)"></rect>' +
      '<rect x="414" y="90" width="32" height="502" fill="url(#map-road)"></rect>' +
      '<rect x="814" y="90" width="32" height="502" fill="url(#map-road)"></rect>' +
      '<line x1="0" y1="74" x2="1200" y2="74" stroke="#fff" stroke-width="2" stroke-dasharray="14 10" opacity=".9"></line>' +
      '<line x1="0" y1="612" x2="1200" y2="612" stroke="#fff" stroke-width="2" stroke-dasharray="14 10" opacity=".9"></line>' +
      '<line x1="430" y1="90" x2="430" y2="592" stroke="#fff" stroke-width="2" stroke-dasharray="12 10" opacity=".9"></line>' +
      '<line x1="830" y1="90" x2="830" y2="592" stroke="#fff" stroke-width="2" stroke-dasharray="12 10" opacity=".9"></line>' +
      '</g>' +
      // 分区标签
      '<g class="map-zone-label"><text x="34" y="48" class="map-zone-text">A 区 · 1–12 号楼</text><text x="434" y="48" class="map-zone-text">B 区 · 13–24 号楼</text><text x="834" y="48" class="map-zone-text">C 区 · 25–35 号楼</text></g>' +
      // 消防通道（图例可切换）
      '<g data-layer="fire" class="map-layer">' +
      '<rect x="6" y="6" width="1188" height="688" rx="16" fill="none" stroke="#f97316" stroke-width="5" stroke-dasharray="18 12" opacity=".55"></rect>' +
      '<text x="22" y="84" text-anchor="start" fill="#c2410c" font-size="12" font-weight="700">消防通道 · 禁止占用</text>' +
      '</g>' +
      // 停车区域（图例可切换）
      '<g data-layer="parking" class="map-layer">' +
      '<rect x="60" y="646" width="410" height="42" rx="9" fill="#e0f2fe" stroke="#38bdf8" stroke-width="1.6"></rect>' +
      '<text x="265" y="672" text-anchor="middle" font-size="14" font-weight="700" fill="#0369a1">地下车库 A 区 · A-001 ~ A-018</text>' +
      '<rect x="730" y="646" width="410" height="42" rx="9" fill="#e0f2fe" stroke="#38bdf8" stroke-width="1.6"></rect>' +
      '<text x="935" y="672" text-anchor="middle" font-size="14" font-weight="700" fill="#0369a1">地下车库 B 区 · B-001 ~ B-018</text>' +
      '</g>' +
      // 公共设施
      '<g data-layer="facility" class="map-layer">' + facHtml + '</g>' +
      // 楼栋
      '<g data-layer="building" class="map-layer">' + bHtml + '</g>' +
      // 图例说明
      '<g class="map-compass" transform="translate(1130,620)"><circle r="26" fill="#fff" stroke="#cbd5e1" stroke-width="1.5"></circle><path d="M0 -17 L8 8 L0 3 L-8 8 Z" fill="#0e7490"></path><text x="0" y="-30" text-anchor="middle" font-size="11" fill="#64748b">N</text></g>' +
      '</svg>'

    var html = '<div class="hl-map-shell">' +
      '<div class="hl-map-canvas">' +
      '<div class="hl-map-zoom"><button type="button" class="btn btn-sm btn-light" data-map-zoom="in" title="放大"><i class="bi bi-plus-lg"></i></button>' +
      '<button type="button" class="btn btn-sm btn-light" data-map-zoom="out" title="缩小"><i class="bi bi-dash-lg"></i></button>' +
      '<button type="button" class="btn btn-sm btn-light" data-map-zoom="reset" title="复位"><i class="bi bi-arrows-angle-contract"></i></button></div>' +
      svg +
      '<div class="hl-map-tip" hidden></div>' +
      '</div>' +
      '<div class="hl-map-info" hidden></div>' +
      '</div>'

    container.innerHTML = html
    var shell = container.querySelector('.hl-map-shell')
    var svgNode = container.querySelector('.hl-sitemap-svg')
    var tip = container.querySelector('.hl-map-tip')
    var info = container.querySelector('.hl-map-info')
    var byId = {}
    buildings.forEach(function (b) { byId[b.id] = b })

    function applyZoom() {
      svgNode.setAttribute('viewBox', zoom.x + ' ' + zoom.y + ' ' + zoom.w + ' ' + zoom.h)
    }
    container.querySelectorAll('[data-map-zoom]').forEach(function (btn) {
      btn.addEventListener('click', function () {
        var k = btn.getAttribute('data-map-zoom')
        if (k === 'reset') { zoom = { x: -56, y: 0, w: 1256, h: 700 } }
        else {
          var f = k === 'in' ? 0.82 : 1.22
          var cx = zoom.x + zoom.w / 2
          var cy = zoom.y + zoom.h / 2
          var nw = Math.min(1256, Math.max(420, zoom.w * f))
          var nh = nw * (700 / 1256)
          zoom = { x: cx - nw / 2, y: cy - nh / 2, w: nw, h: nh }
          zoom.x = Math.max(-56, Math.min(1200 - zoom.w, zoom.x))
          zoom.y = Math.max(0, Math.min(700 - zoom.h, zoom.y))
        }
        applyZoom()
      })
    })

    function roleHome() {
      var u = window.HL.currentUser && window.HL.currentUser()
      if (!u) return window.HL.rel('login.html')
      var m = {
        owner: 'owner/my-repairs.html', worker: 'worker/tasks.html', logistics: 'admin/orders.html',
        sysadmin: 'admin/dashboard.html', dispatcher: 'dispatcher/workbench.html',
        security: 'security/workbench.html', greening: 'gardener/tasks.html', equipment: 'admin/equipment.html'
      }
      return window.HL.rel(m[u.role] || 'login.html')
    }

    function showTip(b, evt) {
      var hh = householdsOf(b)
      tip.innerHTML = '<b>' + esc(b.name) + '</b><span>' + esc(b.zone || '') + ' · ' + (b.units || 0) + ' 个单元 · ' + (b.floors || 0) + ' 层 · 约 ' + hh + ' 户</span>'
      tip.hidden = false
      var rect = container.getBoundingClientRect()
      var x = evt.clientX - rect.left + 14
      var y = evt.clientY - rect.top - 44
      if (x + 240 > rect.width) x = evt.clientX - rect.left - 240
      if (y < 4) y = evt.clientY - rect.top + 16
      tip.style.left = x + 'px'
      tip.style.top = y + 'px'
    }

    function showInfo(b) {
      currentB = b
      var st = stats[b.id] || {}
      var hh = householdsOf(b)
      var worker = st.workerName || '—'
      var workerLine = worker + (st.workerTrade ? '（' + esc(st.workerTrade) + '）' : '')
      var link = roleHome()
      info.innerHTML = '<button type="button" class="btn-close hl-map-info-close" aria-label="关闭"></button>' +
        '<div class="hl-map-info-head"><span class="hl-map-info-badge" style="background:' + (ZONE_COLORS[b.zone ? b.zone.charAt(0) : 'A'] || ZONE_COLORS.A).fill + '">' + esc(b.id) + '</span>' +
        '<div><div class="hl-map-info-title">' + esc(b.name) + '</div><div class="small text-secondary">' + esc(b.zone || '') + ' · ' + esc(b.id) + '</div></div></div>' +
        '<div class="hl-map-info-grid">' +
        '<div><span>单元 / 楼层</span><b>' + (b.units || 0) + ' 个单元 · ' + (b.floors || 0) + ' 层</b></div>' +
        '<div><span>户数（约）</span><b>' + hh + ' 户</b></div>' +
        '<div><span>建筑面积（约）</span><b>' + (b.area || 0) + ' ㎡</b></div>' +
        '<div><span>建成年份</span><b>' + (b.year || '—') + ' 年</b></div>' +
        '<div><span>责任维修人员</span><b>' + workerLine + '</b></div>' +
        '<div><span>累计报修 / 待处理</span><b>' + (st.orderCount || 0) + ' 单 / <span class="' + (st.pending ? 'text-danger' : '') + '">' + (st.pending || 0) + ' 单</span></b></div>' +
        '</div>' +
        '<div class="hl-map-info-actions">' +
        '<a class="btn btn-sm btn-primary" href="' + link + '"><i class="bi bi-tools me-1"></i>' + (window.HL.currentUser && window.HL.currentUser() && window.HL.currentUser().role === 'owner' ? '我要报修' : '进入工作台') + '</a>' +
        '<a class="btn btn-sm btn-outline-secondary" href="#notice-all" data-map-close><i class="bi bi-megaphone me-1"></i>查看公告</a>' +
        '<button type="button" class="btn btn-sm btn-outline-secondary" data-map-close>关闭</button>' +
        '</div>'
      info.hidden = false
      shell.classList.add('has-info')
      info.querySelector('.hl-map-info-close').addEventListener('click', hideInfo)
      info.querySelectorAll('[data-map-close]').forEach(function (el) {
        el.addEventListener('click', function (e) { if (el.tagName === 'BUTTON') hideInfo() })
      })
      if (window.innerWidth < 992) info.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
    }

    function hideInfo() {
      info.hidden = true
      shell.classList.remove('has-info')
      currentB = null
      container.querySelectorAll('.map-bld.selected').forEach(function (g) { g.classList.remove('selected') })
    }

    svgNode.addEventListener('mouseover', function (e) {
      var g = e.target.closest ? e.target.closest('.map-bld') : null
      if (g) showTip(byId[g.getAttribute('data-b')], e)
    })
    svgNode.addEventListener('mousemove', function (e) {
      if (!tip.hidden) {
        var g = e.target.closest ? e.target.closest('.map-bld') : null
        if (g) showTip(byId[g.getAttribute('data-b')], e)
      }
    })
    svgNode.addEventListener('mouseout', function (e) {
      var g = e.target.closest ? e.target.closest('.map-bld') : null
      if (g) tip.hidden = true
    })
    svgNode.addEventListener('click', function (e) {
      var g = e.target.closest ? e.target.closest('.map-bld') : null
      if (!g) { hideInfo(); return }
      var b = byId[g.getAttribute('data-b')]
      container.querySelectorAll('.map-bld.selected').forEach(function (x) { x.classList.remove('selected') })
      g.classList.add('selected')
      tip.hidden = true
      showInfo(b)
    })
    svgNode.addEventListener('keydown', function (e) {
      if (e.key !== 'Enter' && e.key !== ' ') return
      var g = e.target.closest ? e.target.closest('.map-bld') : null
      if (g) { e.preventDefault(); g.dispatchEvent(new MouseEvent('click', { bubbles: true })) }
    })

    // 图例（由页面渲染，data-map-layer 按钮）
    document.querySelectorAll('[data-map-layer]').forEach(function (btn) {
      var layer = btn.getAttribute('data-map-layer')
      var active = !hidden[layer]
      btn.classList.toggle('active', active)
      btn.onclick = function () {
        hidden[layer] = !hidden[layer]
        btn.classList.toggle('active', !hidden[layer])
        container.querySelectorAll('[data-layer="' + layer + '"]').forEach(function (g) {
          g.style.display = hidden[layer] ? 'none' : ''
        })
      }
    })
  }

  window.HL = window.HL || {}
  window.HL.SiteMap = { render: render, FACILITIES: FACILITIES }
})(window)
