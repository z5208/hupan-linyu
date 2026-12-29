/*!
 * 公共组件：状态徽章 / 紧急程度标签 / 星级 / 统计卡片 / 空状态 / 图表封装
 * 全部返回 HTML 字符串或挂载函数，页面直接使用
 */
(function (window) {
  'use strict'
  const D = window.HL.DICT
  const esc = window.HL.escapeHtml

  const C = {
    /** 工单状态徽章 */
    statusBadge(status) {
      const s = D.orderStatus[status] || D.orderStatus[0]
      return `<span class="badge rounded-pill ${s.badge}">${s.label}</span>`
    },

    /** 紧急程度标签（紧急/特急 标红） */
    priorityTag(priority, withLabel) {
      const p = D.priority[priority] || D.priority[0]
      const star = priority >= 2 ? '★' : priority === 1 ? '▲' : ''
      const label = withLabel === false ? '' : `<span class="ms-1">${p.label}</span>`
      if (priority === 0) return `<span class="text-secondary">普通</span>`
      return `<span class="badge rounded-pill ${p.badge}">${star}${label}</span>`
    },

    /** 星级显示（静态） */
    stars(score, size) {
      const px = size || 16
      let html = ''
      for (let i = 1; i <= 5; i++) {
        html += `<i class="bi ${i <= score ? 'bi-star-fill text-warning' : 'bi-star text-secondary'}" style="font-size:${px}px"></i>`
      }
      return html
    },

    /** 星级输入（可交互，绑定 input 事件） */
    starInput(field) {
      const id = `star-${field || 'rating'}`
      return `<div class="hl-star-input" id="${id}">
        ${[1, 2, 3, 4, 5].map((i) => `<i class="bi bi-star text-secondary" data-v="${i}" style="font-size:26px;cursor:pointer"></i>`).join('')}
      </div>`
    },

    /**
     * 统计卡片（v6 改版：图标徽章 + 大号数值 + 说明 + 序号水印 + 柔光底色）
     * 兼容原签名 { title, value, icon, extra, color }，其余页面无需改动。
     */
    statCard({ title, value, icon, extra, color }) {
      const cls = color || 'stat-card--cyan'
      const iconCls = icon || 'bi-bar-chart'
      return `<div class="stat-card ${cls}">
        <span class="stat-card-icon"><i class="bi ${iconCls}"></i></span>
        <div class="stat-card-body">
          <div class="stat-card-label">${esc(title)}</div>
          <div class="stat-card-value">${value}</div>
          <div class="stat-card-extra">${extra || ''}</div>
        </div>
      </div>`
    },

    /** 空状态 */
    empty(text, hint) {
      return `<div class="hl-empty">
        <i class="bi bi-inbox" style="font-size:44px;color:#cbd5e1"></i>
        <div class="mt-2 text-secondary">${esc(text || '暂无数据')}</div>
        ${hint ? `<div class="text-secondary" style="font-size:13px">${esc(hint)}</div>` : ''}
      </div>`
    },

    /** 头像占位 */
    avatar(name, color) {
      const ch = (name || '?').slice(0, 1)
      return `<span class="hl-avatar" style="background:${color || '#0e7490'}">${esc(ch)}</span>`
    },

    /** 照片缩略图：带 data-photo，点击可放大查看 */
    photo(src, alt) {
      return `<img src="${src}" alt="${esc(alt || '照片')}" class="hl-photo" loading="lazy" data-photo="1" title="点击放大">`
    },

    /** 照片墙：缩略图列表（无照片返回空串） */
    photoWall(photos, convertUrl) {
      const list = (photos || []).filter(Boolean)
      if (!list.length) return ''
      return '<div class="hl-photo-wall">' + list.map(function (p) {
        const src = convertUrl ? convertUrl(p) : p
        return `<img src="${src}" alt="现场照片" class="hl-photo" loading="lazy" data-photo="1" title="点击放大">`
      }).join('') + '</div>'
    }
  }

  /** ECharts 封装：初始化 + 自适应 */
  function initChart(el, option) {
    const chart = echarts.init(el)
    chart.setOption(option)
    const resize = () => chart.resize()
    window.addEventListener('resize', resize)
    return { chart, resize }
  }

  /** 全屏查看照片（点击遮罩或按 Esc 关闭） */
  function lightbox(src, caption) {
    if (!src) return
    var old = document.getElementById('hl-lightbox')
    if (old) old.remove()
    var box = document.createElement('div')
    box.id = 'hl-lightbox'
    box.className = 'hl-lightbox'
    box.innerHTML = '<button type="button" class="hl-lightbox-close" aria-label="关闭"><i class="bi bi-x-lg"></i></button>' +
      '<img src="' + src + '" alt="现场照片">' +
      (caption ? '<div class="hl-lightbox-cap">' + window.HL.escapeHtml(caption) + '</div>' : '')
    box.addEventListener('click', function (e) {
      if (e.target === box || e.target.closest('.hl-lightbox-close')) box.remove()
    })
    document.body.appendChild(box)
    document.body.classList.add('hl-lightbox-open')
    var onKey = function (e) { if (e.key === 'Escape') { box.remove(); document.body.classList.remove('hl-lightbox-open'); document.removeEventListener('keydown', onKey) } }
    document.addEventListener('keydown', onKey)
  }
  document.addEventListener('click', function (e) {
    var t = e.target
    if (t && t.getAttribute && t.getAttribute('data-photo')) {
      e.preventDefault()
      lightbox(t.getAttribute('src'), t.getAttribute('alt'))
    }
  })

  window.HL = window.HL || {}
  Object.assign(window.HL, { C, initChart, lightbox })
})(window)