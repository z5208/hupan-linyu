/*!
 * 湖畔林语后勤管理平台 · 全局工具与字典
 * 经典 IIFE 全局命名空间（兼容 file:// 直接打开）
 */
(function (window) {
  'use strict'

  // ---------------- 字典（对齐项目概要 §8 约定） ----------------
  const DICT = {
    /* 工单状态：0待处理 / 1处理中 / 2已完成 */
    orderStatus: {
      0: { label: '待处理', badge: 'bg-warning text-dark' },
      1: { label: '处理中', badge: 'bg-primary' },
      2: { label: '已完成', badge: 'bg-success' },
    3: { label: '已取消', badge: 'bg-secondary' }
    },
    /* 紧急程度：0普通 / 1紧急 / 2特急 */
    priority: {
      0: { label: '普通', badge: 'bg-secondary', color: '#64748b' },
      1: { label: '紧急', badge: 'bg-danger', color: '#f56c6c' },
      2: { label: '特急', badge: 'bg-danger', color: '#e02020' }
    },
    role: {
      sysadmin: { label: '系统管理员', color: '#7c3aed' },
      logistics: { label: '后勤管理员', color: '#0e7490' },
      worker: { label: '维修人员', color: '#d97706' },
      owner: { label: '业主', color: '#16a34a' },
      dispatcher: { label: '接线员', color: '#0ea5e9' },
      security: { label: '保安', color: '#0891b2' },
      greening: { label: '绿化养护员', color: '#65a30d' },
      equipment: { label: '设备管理员', color: '#b45309' }
    },
    faultTypes: ['水管漏水', '电路故障', '电梯故障', '门锁门窗', '燃气问题', '照明灯具', '公共设施', '其他'],
    flowType: {
      in: { label: '进货入库', badge: 'bg-success' },
      out: { label: '领用出库', badge: 'bg-warning text-dark' },
      check: { label: '盘点调整', badge: 'bg-info text-dark' }
    },
    shifts: {
      MORNING: { label: '早班', time: '08:00-16:00' },
      EVENING: { label: '晚班', time: '16:00-00:00' },
      NIGHT: { label: '夜班', time: '00:00-08:00' }
    },
    buildings: [
      { id: 'B1', name: '1号楼', units: 2, floors: 17, area: 6500, zone: 'A区', year: 2014, workerId: 1, x: 60, y: 96, w: 92, h: 60 },
      { id: 'B2', name: '2号楼', units: 4, floors: 20, area: 15200, zone: 'A区', year: 2015, workerId: 2, x: 178, y: 96, w: 92, h: 60 },
      { id: 'B3', name: '3号楼', units: 2, floors: 23, area: 8700, zone: 'A区', year: 2016, workerId: 3, x: 296, y: 96, w: 92, h: 60 },
      { id: 'B4', name: '4号楼', units: 3, floors: 26, area: 14800, zone: 'A区', year: 2017, workerId: 4, x: 60, y: 202, w: 92, h: 60 },
      { id: 'B5', name: '5号楼', units: 2, floors: 15, area: 5700, zone: 'A区', year: 2018, workerId: 5, x: 178, y: 202, w: 92, h: 60 },
      { id: 'B6', name: '6号楼', units: 3, floors: 18, area: 10300, zone: 'A区', year: 2019, workerId: 6, x: 296, y: 202, w: 92, h: 60 },
      { id: 'B7', name: '7号楼', units: 2, floors: 21, area: 8000, zone: 'A区', year: 2020, workerId: 7, x: 60, y: 308, w: 92, h: 60 },
      { id: 'B8', name: '8号楼', units: 4, floors: 24, area: 18200, zone: 'A区', year: 2021, workerId: 8, x: 178, y: 308, w: 92, h: 60 },
      { id: 'B9', name: '9号楼', units: 2, floors: 27, area: 10300, zone: 'A区', year: 2013, workerId: 9, x: 296, y: 308, w: 92, h: 60 },
      { id: 'B10', name: '10号楼', units: 3, floors: 16, area: 9100, zone: 'A区', year: 2014, workerId: 10, x: 60, y: 414, w: 92, h: 60 },
      { id: 'B11', name: '11号楼', units: 2, floors: 19, area: 7200, zone: 'A区', year: 2015, workerId: 11, x: 178, y: 414, w: 92, h: 60 },
      { id: 'B12', name: '12号楼', units: 3, floors: 22, area: 12500, zone: 'A区', year: 2016, workerId: 12, x: 296, y: 414, w: 92, h: 60 },
      { id: 'B13', name: '13号楼', units: 2, floors: 25, area: 9500, zone: 'B区', year: 2017, workerId: 1, x: 460, y: 96, w: 92, h: 60 },
      { id: 'B14', name: '14号楼', units: 4, floors: 14, area: 10600, zone: 'B区', year: 2018, workerId: 2, x: 578, y: 96, w: 92, h: 60 },
      { id: 'B15', name: '15号楼', units: 2, floors: 17, area: 6500, zone: 'B区', year: 2019, workerId: 3, x: 696, y: 96, w: 92, h: 60 },
      { id: 'B16', name: '16号楼', units: 3, floors: 20, area: 11400, zone: 'B区', year: 2020, workerId: 4, x: 460, y: 202, w: 92, h: 60 },
      { id: 'B17', name: '17号楼', units: 2, floors: 23, area: 8700, zone: 'B区', year: 2021, workerId: 5, x: 578, y: 202, w: 92, h: 60 },
      { id: 'B18', name: '18号楼', units: 3, floors: 26, area: 14800, zone: 'B区', year: 2013, workerId: 6, x: 696, y: 202, w: 92, h: 60 },
      { id: 'B19', name: '19号楼', units: 2, floors: 15, area: 5700, zone: 'B区', year: 2014, workerId: 7, x: 460, y: 308, w: 92, h: 60 },
      { id: 'B20', name: '20号楼', units: 4, floors: 18, area: 13700, zone: 'B区', year: 2015, workerId: 8, x: 578, y: 308, w: 92, h: 60 },
      { id: 'B21', name: '21号楼', units: 2, floors: 21, area: 8000, zone: 'B区', year: 2016, workerId: 9, x: 696, y: 308, w: 92, h: 60 },
      { id: 'B22', name: '22号楼', units: 3, floors: 24, area: 13700, zone: 'B区', year: 2017, workerId: 10, x: 460, y: 414, w: 92, h: 60 },
      { id: 'B23', name: '23号楼', units: 2, floors: 27, area: 10300, zone: 'B区', year: 2018, workerId: 11, x: 578, y: 414, w: 92, h: 60 },
      { id: 'B24', name: '24号楼', units: 3, floors: 16, area: 9100, zone: 'B区', year: 2019, workerId: 12, x: 696, y: 414, w: 92, h: 60 },
      { id: 'B25', name: '25号楼', units: 2, floors: 19, area: 7200, zone: 'C区', year: 2020, workerId: 1, x: 860, y: 96, w: 92, h: 60 },
      { id: 'B26', name: '26号楼', units: 4, floors: 22, area: 16700, zone: 'C区', year: 2021, workerId: 2, x: 978, y: 96, w: 92, h: 60 },
      { id: 'B27', name: '27号楼', units: 2, floors: 25, area: 9500, zone: 'C区', year: 2013, workerId: 3, x: 1096, y: 96, w: 92, h: 60 },
      { id: 'B28', name: '28号楼', units: 3, floors: 14, area: 8000, zone: 'C区', year: 2014, workerId: 4, x: 860, y: 202, w: 92, h: 60 },
      { id: 'B29', name: '29号楼', units: 2, floors: 17, area: 6500, zone: 'C区', year: 2015, workerId: 5, x: 978, y: 202, w: 92, h: 60 },
      { id: 'B30', name: '30号楼', units: 3, floors: 20, area: 11400, zone: 'C区', year: 2016, workerId: 6, x: 1096, y: 202, w: 92, h: 60 },
      { id: 'B31', name: '31号楼', units: 2, floors: 23, area: 8700, zone: 'C区', year: 2017, workerId: 7, x: 860, y: 308, w: 92, h: 60 },
      { id: 'B32', name: '32号楼', units: 4, floors: 26, area: 19800, zone: 'C区', year: 2018, workerId: 8, x: 978, y: 308, w: 92, h: 60 },
      { id: 'B33', name: '33号楼', units: 2, floors: 15, area: 5700, zone: 'C区', year: 2019, workerId: 9, x: 1096, y: 308, w: 92, h: 60 },
      { id: 'B34', name: '34号楼', units: 3, floors: 18, area: 10300, zone: 'C区', year: 2020, workerId: 10, x: 860, y: 414, w: 92, h: 60 },
      { id: 'B35', name: '35号楼', units: 2, floors: 21, area: 8000, zone: 'C区', year: 2021, workerId: 11, x: 978, y: 414, w: 92, h: 60 }
    ],
    /* v5 新增字典 */
    staffPost: {
      worker: { label: '维修人员', color: '#d97706' },
      security: { label: '保安', color: '#0891b2' },
      greening: { label: '绿化养护员', color: '#65a30d' },
      equipment: { label: '设备管理员', color: '#b45309' }
    },
    equipCategory: { WATER: '给排水', ELECTRIC: '供配电', ELEVATOR: '电梯', FIRE: '消防', OTHER: '其他' },
    equipStatus: { 0: { label: '正常', badge: 'bg-success' }, 1: { label: '维修中', badge: 'bg-warning text-dark' }, 2: { label: '停用', badge: 'bg-secondary' } },
    maintStatus: { 0: { label: '待处理', badge: 'bg-warning text-dark' }, 1: { label: '处理中', badge: 'bg-primary' }, 2: { label: '已完成', badge: 'bg-success' } },
    inspectionFreq: { DAILY: '每日', WEEKLY: '每周', MONTHLY: '每月' },
    patrolStatus: { 正常: 'bg-success', 异常: 'bg-danger' },
    eventLevel: { 一般: 'bg-warning text-dark', 紧急: 'bg-danger' },
    eventStatus: { 0: { label: '待处理', badge: 'bg-warning text-dark' }, 1: { label: '处理中', badge: 'bg-primary' }, 2: { label: '已处置', badge: 'bg-success' } },
    greenStatus: { 0: { label: '待执行', badge: 'bg-warning text-dark' }, 1: { label: '进行中', badge: 'bg-primary' }, 2: { label: '已完成', badge: 'bg-success' } },
    visitorStatus: { 在访: 'bg-primary', 已离开: 'bg-secondary', 已婉拒: 'bg-danger' },
    vehicleType: { 月租: 'bg-primary', 临停: 'bg-info text-dark', 访客: 'bg-warning text-dark' },
    vehicleStatus: { 正常: 'bg-success', 即将到期: 'bg-warning text-dark', 已过期: 'bg-danger', 黑名单: 'bg-dark' },
    /* v9 小区综合治理字典 */
    feeTypes: ['物业费', '水费', '电费', '车位管理费', '装修垃圾清运费'],
    feeStatus: { 0: { label: '待缴', badge: 'bg-warning text-dark' }, 1: { label: '已缴', badge: 'bg-success' } },
    payMethods: ['微信', '支付宝', '物业前台', '银行卡'],
    renovationStatus: {
      0: { label: '待审核', badge: 'bg-warning text-dark' },
      1: { label: '施工中', badge: 'bg-primary' },
      2: { label: '已完工', badge: 'bg-success' },
      3: { label: '已驳回', badge: 'bg-danger' }
    },
    voteStatus: { 0: { label: '未开始', badge: 'bg-secondary' }, 1: { label: '进行中', badge: 'bg-primary' }, 2: { label: '已结束', badge: 'bg-success' } },
    hotline: '0792-8888666',
    emergencyHotline: '0792-8110119'
  }

  // ---------------- 工具函数 ----------------
  const pad = (n) => String(n).padStart(2, '0')

  const fmt = {
    /** YYYY-MM-DD HH:mm:ss */
    datetime(val) {
      if (!val) return '-'
      const d = new Date(val)
      if (isNaN(d.getTime())) return String(val)
      return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
    },
    /** YYYY-MM-DD */
    date(val) {
      if (!val) return '-'
      const d = new Date(val)
      if (isNaN(d.getTime())) return String(val)
      return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
    },
    /** 相对时间 */
    ago(val) {
      if (!val) return '-'
      const diff = Date.now() - new Date(val).getTime()
      if (diff < 60000) return '刚刚'
      if (diff < 3600000) return Math.floor(diff / 60000) + ' 分钟前'
      if (diff < 86400000) return Math.floor(diff / 3600000) + ' 小时前'
      return Math.floor(diff / 86400000) + ' 天前'
    },
    /** n 天前的 ISO 时间（种子数据用） */
    daysAgo(offset, hour = 9, minute = 30) {
      const d = new Date()
      d.setDate(d.getDate() + offset)
      d.setHours(hour, minute, 0, 0)
      return d.toISOString()
    },
    /** 随机整数 [min,max] */
    rand(min, max) {
      return Math.floor(Math.random() * (max - min + 1)) + min
    },
    /** 随机取一个 */
    pick(arr) {
      return arr[Math.floor(Math.random() * arr.length)]
    }
  }

  /** 安全读取 localStorage（file:// 等环境可能受限） */
  const store = {
    get(key, fallback) {
      try {
        const raw = localStorage.getItem(key)
        return raw === null ? fallback : JSON.parse(raw)
      } catch (e) {
        return fallback
      }
    },
    set(key, val) {
      try {
        localStorage.setItem(key, JSON.stringify(val))
      } catch (e) { /* 忽略：仅内存生效 */ }
    },
    remove(key) {
      try { localStorage.removeItem(key) } catch (e) { /* ignore */ }
    }
  }

  /** HTML 转义（防 XSS 演示） */
  const escapeHtml = (str) =>
    String(str == null ? '' : str).replace(/[&<>"']/g, (c) => ({
      '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
    }[c]))

  /**
   * 上下文路径（Web 应用部署上下文，如 /hupan-linyu；部署在 ROOT 时为空串）。
   * 由当前脚本自身 URL 推导，因此不依赖页面层级，上下文变化不会产生 404。
   */
  const CTX = (function () {
    try {
      const s = document.currentScript
      if (s && s.src && /^https?:/i.test(s.src)) {
        const m = /^(?:https?:)?\/\/[^/]+(\/.*?)?\/assets\/js\/[^\/]+\.js(?:\?.*)?$/i.exec(s.src)
        if (m && m[1]) return m[1] === '/' ? '' : m[1]
      }
    } catch (e) { /* 忽略 */ }
    return ''
  })()

  /** 跨目录路径：Web 环境返回带上下文前缀的绝对路径；file:// 环境回退为相对路径 */
  const rel = (path) => {
    const clean = String(path).replace(/^\/+/, '')
    if (location.protocol === 'file:') {
      const dirs = location.pathname.split('/')
      dirs.pop()
      const depth = dirs.filter(Boolean).length
      return (depth ? '../'.repeat(depth) : '') + clean
    }
    return (CTX + '/' + clean).replace(/\/{2,}/g, '/')
  }

  /** 轻量 Toast 提示（不依赖 Bootstrap 组件实例） */
  const toast = (message, type = 'info', timeout = 2600) => {
    const map = { info: 'text-bg-primary', success: 'text-bg-success', danger: 'text-bg-danger', warning: 'text-bg-warning' }
    const box = document.createElement('div')
    box.className = 'position-fixed top-0 end-0 p-3'
    box.style.zIndex = 3000
    box.innerHTML = `<div class="toast show align-items-center border-0 ${map[type] || map.info}"><div class="d-flex"><div class="toast-body">${escapeHtml(message)}</div><button type="button" class="btn-close btn-close-white me-2 m-auto" data-dismiss></button></div></div>`
    document.body.appendChild(box)
    box.querySelector('[data-dismiss]').addEventListener('click', () => box.remove())
    setTimeout(() => { box.remove() }, timeout)
  }

  window.HL = window.HL || {}
  Object.assign(window.HL, { DICT, fmt, store, escapeHtml, rel, toast, pick: fmt.pick, rand: fmt.rand, CTX })

  /** 前端构建版本（排查缓存问题时可在控制台核对） */
  const VERSION = 'v5.0'
  window.HL.VERSION = VERSION
  if (window.console && console.info) console.info('[HL] 前端版本', VERSION)

  /** 全局兜底：未捕获的脚本错误以提示条呈现，避免"点了没反应"无迹可查 */
  window.addEventListener('error', function (e) {
    try {
      toast('页面脚本错误：' + (e.message || '未知错误') + '（请按 Ctrl+F5 强制刷新）', 'danger', 6000)
    } catch (ignored) { /* 忽略 */ }
  })
  window.addEventListener('unhandledrejection', function (e) {
    try {
      const r = e.reason || {}
      toast('操作失败：' + (r.message || '请求异常') + '（请按 Ctrl+F5 强制刷新）', 'danger', 6000)
    } catch (ignored) { /* 忽略 */ }
  })
})(window)
  /** 防抖：搜索框等高频输入统一 300ms 防抖，避免每次按键打接口 */
  const debounce = (fn, wait) => {
    let timer = null
    return function () {
      const args = arguments
      const self = this
      clearTimeout(timer)
      timer = setTimeout(function () { fn.apply(self, args) }, wait || 300)
    }
  }

  /** 附件访问地址：后端返回 /upload/...，需拼接 Web 上下文前缀 */
  const fileUrl = (path) => {
    if (!path) return ''
    if (/^https?:/i.test(path)) return path
    return window.HL.rel(path)
  }

  window.HL = window.HL || {}
  Object.assign(window.HL, { debounce, fileUrl })