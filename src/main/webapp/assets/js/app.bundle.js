/*! 自动生成：由 scripts/build-bundle.mjs 合并 utils/mock/api/components，请勿手工修改 */
;
/* ---------- assets/js/utils.js ---------- */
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
;
/* ---------- assets/js/mock/seed.js ---------- */
/*!
 * 种子数据（模拟 MySQL 8 张表：owner/repair_order/worker/warehouse_item/
 * stock_flow/repair_archive/evaluation/schedule）
 * 日期以“今天”为锚点动态生成，保证演示数据新鲜。
 */
(function (window) {
  'use strict'
  const F = window.HL.fmt
  const D = window.HL.DICT

  /* 占位故障照片（内联 SVG，模拟上传图片） */
  function photoSvg(color, text) {
    return 'data:image/svg+xml;utf8,' + encodeURIComponent(
      `<svg xmlns="http://www.w3.org/2000/svg" width="320" height="200"><rect width="320" height="200" fill="${color}"/><text x="160" y="104" font-size="22" fill="#fff" text-anchor="middle">${text}</text></svg>`
    )
  }
  const PHOTOS = {
    leak: photoSvg('#0e7490', '漏水现场'),
    electric: photoSvg('#b45309', '电路故障'),
    elevator: photoSvg('#7c3aed', '电梯故障'),
    door: photoSvg('#16a34a', '门锁门窗')
  }

  /** 演示账号（登录页快捷填充；真实项目密码加密存储） */
  const DEMO_ACCOUNTS = [
    { role: 'sysadmin', username: 'admin', password: '123456', name: '系统管理员' },
    { role: 'logistics', username: 'hqadmin', password: '123456', name: '后勤管理员·王芳' },
    { role: 'worker', username: 'worker1', password: '123456', name: '维修人员·张建国' },
    { role: 'dispatcher', username: 'callcenter', password: '123456', name: '接线员·小林' },
    { role: 'security', username: 'security1', password: '123456', name: '保安·赵铁柱' },
    { role: 'greening', username: 'gardener1', password: '123456', name: '绿化·李园' },
    { role: 'equipment', username: 'equipment1', password: '123456', name: '设备·吴国庆' },
    { role: 'owner', username: 'owner1', password: '123456', name: '业主·李明' }
  ]

  function createSeed() {
    const users = [
      { id: 1, username: 'admin', password: '123456', name: '系统管理员', phone: '13800000001', role: 'sysadmin', enabled: true, createdAt: F.daysAgo(-120) },
      { id: 2, username: 'hqadmin', password: '123456', name: '王芳', phone: '13800000002', role: 'logistics', enabled: true, createdAt: F.daysAgo(-110) },
      { id: 3, username: 'worker1', password: '123456', name: '张建国', phone: '13800000003', role: 'worker', enabled: true, createdAt: F.daysAgo(-100) },
      { id: 4, username: 'worker2', password: '123456', name: '刘强', phone: '13800000004', role: 'worker', enabled: true, createdAt: F.daysAgo(-100) },
      { id: 5, username: 'worker3', password: '123456', name: '陈刚', phone: '13800000005', role: 'worker', enabled: true, createdAt: F.daysAgo(-98) },
      { id: 6, username: 'owner1', password: '123456', name: '李明', phone: '13800000006', role: 'owner', enabled: true, createdAt: F.daysAgo(-90) },
      { id: 7, username: 'owner2', password: '123456', name: '刘洋', phone: '13800000007', role: 'owner', enabled: true, createdAt: F.daysAgo(-80) },
      { id: 8, username: 'owner3', password: '123456', name: '陈静', phone: '13800000008', role: 'owner', enabled: true, createdAt: F.daysAgo(-60) },
      { id: 9, username: 'owner4', password: '123456', name: '赵磊', phone: '13800000009', role: 'owner', enabled: true, createdAt: F.daysAgo(-30) }
    ]

    const workers = [
      { id: 1, userId: 3, name: '张建国', trade: '水电维修', phone: '13800000003', skillLevel: '高级工' },
      { id: 2, userId: 4, name: '刘强', trade: '家电维修', phone: '13800000004', skillLevel: '中级工' },
      { id: 3, userId: 5, name: '陈刚', trade: '木工/门窗', phone: '13800000005', skillLevel: '中级工' }
    ]

    const owners = [
      { id: 1, userId: 6, name: '李明', building: 'B2', room: '2栋3单元1202', phone: '13800000006', registeredAt: F.daysAgo(-90) },
      { id: 2, userId: 7, name: '刘洋', building: 'B1', room: '1栋2单元0805', phone: '13800000007', registeredAt: F.daysAgo(-80) },
      { id: 3, userId: 8, name: '陈静', building: 'B4', room: '4栋1单元1503', phone: '13800000008', registeredAt: F.daysAgo(-60) },
      { id: 4, userId: 9, name: '赵磊', building: 'B3', room: '3栋2单元0601', phone: '13800000009', registeredAt: F.daysAgo(-30) }
    ]

    let orderSeq = 0
    function orderNo(createdAt) {
      orderSeq += 1
      const d = new Date(createdAt)
      return `WO${d.getFullYear()}${String(d.getMonth() + 1).padStart(2, '0')}${String(orderSeq).padStart(3, '0')}`
    }

    const repairOrders = [
      {
        id: 1, ownerId: 1, ownerName: '李明', building: 'B2', room: '2栋3单元1202',
        faultType: '水管漏水', description: '厨房下水管接口处渗水，地面有积水，希望尽快处理。',
        photos: [PHOTOS.leak], priority: 1, status: 0, draft: false,
        createdAt: F.daysAgo(-1, 8, 12), log: [{ time: F.daysAgo(-1, 8, 12), action: '提交报修', by: '李明', note: '系统自动记录' }]
      },
      {
        id: 2, ownerId: 2, ownerName: '刘洋', building: 'B1', room: '1栋2单元0805',
        faultType: '电梯故障', description: '电梯运行时有异响，偶尔停层不准，存在安全隐患。',
        photos: [PHOTOS.elevator], priority: 2, status: 0, draft: false,
        createdAt: F.daysAgo(-1, 9, 40), log: [{ time: F.daysAgo(-1, 9, 40), action: '提交报修', by: '刘洋', note: '系统检测为突发情况（电梯困人风险），已按特急处理' }]
      },
      {
        id: 3, ownerId: 3, ownerName: '陈静', building: 'B4', room: '4栋1单元1503',
        faultType: '电路故障', description: '客厅插座无电，初步判断线路问题，晚上无法使用空调。',
        photos: [PHOTOS.electric], priority: 0, status: 1, assignedWorkerId: 1, assignedWorkerName: '张建国',
        createdAt: F.daysAgo(-2, 15, 20),
        acceptedAt: F.daysAgo(-2, 16, 5), dispatchedAt: F.daysAgo(-2, 16, 30), startedAt: F.daysAgo(-1, 9, 0),
        log: [
          { time: F.daysAgo(-2, 15, 20), action: '提交报修', by: '陈静' },
          { time: F.daysAgo(-2, 16, 5), action: '接单', by: '王芳', note: '后勤管理员接单' },
          { time: F.daysAgo(-2, 16, 30), action: '派单', by: '王芳', note: '指派维修人员：张建国' },
          { time: F.daysAgo(-1, 9, 0), action: '开始处理', by: '张建国', note: '上门维修' }
        ]
      },
      {
        id: 4, ownerId: 4, ownerName: '赵磊', building: 'B3', room: '3栋2单元0601',
        faultType: '门锁门窗', description: '入户门锁芯老化，开关门困难，需要更换。',
        photos: [PHOTOS.door], priority: 1, status: 1, assignedWorkerId: 3, assignedWorkerName: '陈刚',
        createdAt: F.daysAgo(-1, 10, 0), acceptedAt: F.daysAgo(-1, 10, 30), dispatchedAt: F.daysAgo(-1, 11, 0),
        log: [
          { time: F.daysAgo(-1, 10, 0), action: '提交报修', by: '赵磊' },
          { time: F.daysAgo(-1, 10, 30), action: '接单', by: '王芳' },
          { time: F.daysAgo(-1, 11, 0), action: '派单', by: '王芳', note: '指派维修人员：陈刚' }
        ]
      },
      {
        id: 5, ownerId: 1, ownerName: '李明', building: 'B2', room: '2栋3单元1202',
        faultType: '照明灯具', description: '楼道感应灯不亮，夜间出行不便。',
        photos: [], priority: 0, status: 2, assignedWorkerId: 2, assignedWorkerName: '刘强',
        createdAt: F.daysAgo(-6, 9, 0), acceptedAt: F.daysAgo(-6, 9, 40), dispatchedAt: F.daysAgo(-6, 10, 0), startedAt: F.daysAgo(-6, 10, 30), finishedAt: F.daysAgo(-6, 11, 20),
        archiveId: 1,
        log: [
          { time: F.daysAgo(-6, 9, 0), action: '提交报修', by: '李明' },
          { time: F.daysAgo(-6, 9, 40), action: '接单', by: '王芳' },
          { time: F.daysAgo(-6, 10, 0), action: '派单', by: '王芳', note: '指派维修人员：刘强' },
          { time: F.daysAgo(-6, 10, 30), action: '开始处理', by: '刘强' },
          { time: F.daysAgo(-6, 11, 20), action: '完成维修', by: '刘强', note: '维修结果已归档' }
        ]
      },
      {
        id: 6, ownerId: 2, ownerName: '刘洋', building: 'B1', room: '1栋2单元0805',
        faultType: '水管漏水', description: '卫生间花洒软管漏水，需更换软管。',
        photos: [PHOTOS.leak], priority: 0, status: 2, assignedWorkerId: 1, assignedWorkerName: '张建国',
        createdAt: F.daysAgo(-5, 14, 0), acceptedAt: F.daysAgo(-5, 14, 30), dispatchedAt: F.daysAgo(-5, 15, 0), startedAt: F.daysAgo(-5, 15, 40), finishedAt: F.daysAgo(-5, 16, 50),
        archiveId: 2,
        log: [
          { time: F.daysAgo(-5, 14, 0), action: '提交报修', by: '刘洋' },
          { time: F.daysAgo(-5, 14, 30), action: '接单', by: '王芳' },
          { time: F.daysAgo(-5, 15, 0), action: '派单', by: '王芳', note: '指派维修人员：张建国' },
          { time: F.daysAgo(-5, 15, 40), action: '开始处理', by: '张建国' },
          { time: F.daysAgo(-5, 16, 50), action: '完成维修', by: '张建国', note: '维修结果已归档' }
        ]
      },
      {
        id: 7, ownerId: 3, ownerName: '陈静', building: 'B4', room: '4栋1单元1503',
        faultType: '燃气问题', description: '灶台点火困难，怀疑燃气软管老化。',
        photos: [], priority: 1, status: 2, assignedWorkerId: 2, assignedWorkerName: '刘强',
        createdAt: F.daysAgo(-4, 9, 10), acceptedAt: F.daysAgo(-4, 9, 50), dispatchedAt: F.daysAgo(-4, 10, 20), startedAt: F.daysAgo(-4, 10, 50), finishedAt: F.daysAgo(-4, 12, 0),
        archiveId: 3,
        log: [
          { time: F.daysAgo(-4, 9, 10), action: '提交报修', by: '陈静' },
          { time: F.daysAgo(-4, 9, 50), action: '接单', by: '王芳' },
          { time: F.daysAgo(-4, 10, 20), action: '派单', by: '王芳', note: '指派维修人员：刘强' },
          { time: F.daysAgo(-4, 10, 50), action: '开始处理', by: '刘强' },
          { time: F.daysAgo(-4, 12, 0), action: '完成维修', by: '刘强', note: '维修结果已归档' }
        ]
      },
      {
        id: 8, ownerId: 4, ownerName: '赵磊', building: 'B3', room: '3栋2单元0601',
        faultType: '公共设施', description: '地下车库排水渠盖板破损，车辆经过有异响。',
        photos: [], priority: 0, status: 2, assignedWorkerId: 3, assignedWorkerName: '陈刚',
        createdAt: F.daysAgo(-3, 9, 30), acceptedAt: F.daysAgo(-3, 10, 0), dispatchedAt: F.daysAgo(-3, 10, 30), startedAt: F.daysAgo(-3, 11, 0), finishedAt: F.daysAgo(-3, 14, 0),
        archiveId: 4,
        log: [
          { time: F.daysAgo(-3, 9, 30), action: '提交报修', by: '赵磊' },
          { time: F.daysAgo(-3, 10, 0), action: '接单', by: '王芳' },
          { time: F.daysAgo(-3, 10, 30), action: '派单', by: '王芳', note: '指派维修人员：陈刚' },
          { time: F.daysAgo(-3, 11, 0), action: '开始处理', by: '陈刚' },
          { time: F.daysAgo(-3, 14, 0), action: '完成维修', by: '陈刚', note: '维修结果已归档' }
        ]
      },
      {
        id: 9, ownerId: 1, ownerName: '李明', building: 'B2', room: '2栋3单元1202',
        faultType: '电路故障', description: '卫生间插座短路跳闸（草稿示例，尚未提交）。',
        photos: [PHOTOS.electric], priority: 0, status: 0, draft: true,
        createdAt: F.daysAgo(0, 10, 30), log: [{ time: F.daysAgo(0, 10, 30), action: '保存草稿', by: '李明', note: '尚未提交' }]
      }
    ].map((o) => Object.assign({}, o, { orderNo: orderNo(o.createdAt) }))

    const repairArchives = [
      { id: 1, orderId: 5, orderNo: repairOrders[4].orderNo, workerId: 2, workerName: '刘强', content: '更换楼道感应灯 4 盏，测试正常。', materials: [{ itemId: 5, name: 'LED 感应灯', qty: 4 }], repairTime: F.daysAgo(-6, 11, 20), photos: [] },
      { id: 2, orderId: 6, orderNo: repairOrders[5].orderNo, workerId: 1, workerName: '张建国', content: '更换花洒软管（规格 1.5m），接头密封处理，压力测试正常。', materials: [{ itemId: 1, name: '进水软管', qty: 1 }], repairTime: F.daysAgo(-5, 16, 50), photos: [] },
      { id: 3, orderId: 7, orderNo: repairOrders[6].orderNo, workerId: 2, workerName: '刘强', content: '更换燃气软管并加装卡箍，点火测试正常，已提醒业主定期检查。', materials: [{ itemId: 2, name: '燃气软管', qty: 1 }, { itemId: 9, name: '卡箍', qty: 2 }], repairTime: F.daysAgo(-4, 12, 0), photos: [] },
      { id: 4, orderId: 8, orderNo: repairOrders[7].orderNo, workerId: 3, workerName: '陈刚', content: '更换破损盖板（600×400 球墨铸铁），加固边缘，通行正常。', materials: [{ itemId: 10, name: '盖板 600×400', qty: 1 }], repairTime: F.daysAgo(-3, 14, 0), photos: [] }
    ]

    const evaluations = [
      { id: 1, orderId: 5, orderNo: repairOrders[4].orderNo, ownerName: '李明', score: 5, content: '维修及时，服务态度好，灯更换后很亮。', time: F.daysAgo(-5, 18, 0), followUp: false, followUpNote: '' },
      { id: 2, orderId: 6, orderNo: repairOrders[5].orderNo, ownerName: '刘洋', score: 4, content: '水压正常了，就是等待时间稍长。', time: F.daysAgo(-4, 20, 10), followUp: false, followUpNote: '' },
      { id: 3, orderId: 7, orderNo: repairOrders[6].orderNo, ownerName: '陈静', score: 2, content: '上门时间比预约晚了半小时，工具准备不全。', time: F.daysAgo(-3, 21, 0), followUp: true, followUpNote: '已由后勤管理员发起回访整改，要求维修人员规范预约到访时间' },
      { id: 4, orderId: 8, orderNo: repairOrders[7].orderNo, ownerName: '赵磊', score: 5, content: '很专业，盖板换完没有噪音了。', time: F.daysAgo(-2, 17, 30), followUp: false, followUpNote: '' }
    ]

    const warehouseItems = [
      { id: 1, code: 'WT-001', name: '进水软管', category: '管材管件', spec: 'Φ20×1.5m', unit: '根', stock: 26, threshold: 10, price: 15, updatedAt: F.daysAgo(-1, 15, 0) },
      { id: 2, code: 'WT-002', name: '燃气软管', category: '管材管件', spec: 'Φ9.5×1.2m', unit: '根', stock: 8, threshold: 10, price: 22, updatedAt: F.daysAgo(-1, 15, 10) },
      { id: 3, code: 'WT-003', name: '铜芯电线 2.5mm²', category: '电工器材', spec: 'BV 2.5mm² 100m/卷', unit: '卷', stock: 14, threshold: 5, price: 118, updatedAt: F.daysAgo(-2, 9, 0) },
      { id: 4, code: 'WT-004', name: '空气开关 32A', category: '电工器材', spec: 'DZ47-63 1P', unit: '个', stock: 30, threshold: 8, price: 28, updatedAt: F.daysAgo(-2, 9, 20) },
      { id: 5, code: 'WT-005', name: 'LED 感应灯', category: '照明灯具', spec: '9W 声光控', unit: '盏', stock: 12, threshold: 6, price: 35, updatedAt: F.daysAgo(-2, 10, 0) },
      { id: 6, code: 'WT-006', name: '球阀 DN20', category: '管材管件', spec: '全铜', unit: '个', stock: 40, threshold: 10, price: 18, updatedAt: F.daysAgo(-3, 14, 0) },
      { id: 7, code: 'WT-007', name: '玻璃胶', category: '五金辅料', spec: '300ml/支', unit: '支', stock: 22, threshold: 8, price: 12, updatedAt: F.daysAgo(-3, 15, 0) },
      { id: 8, code: 'WT-008', name: '膨胀螺丝', category: '五金辅料', spec: 'M8×60', unit: '盒', stock: 18, threshold: 5, price: 16, updatedAt: F.daysAgo(-4, 10, 0) },
      { id: 9, code: 'WT-009', name: '卡箍', category: '五金辅料', spec: 'Φ13-19', unit: '个', stock: 100, threshold: 20, price: 1.5, updatedAt: F.daysAgo(-4, 10, 30) },
      { id: 10, code: 'WT-010', name: '盖板 600×400', category: '公共设施', spec: '球墨铸铁', unit: '块', stock: 4, threshold: 5, price: 260, updatedAt: F.daysAgo(-3, 10, 0) },
      { id: 11, code: 'WT-011', name: '门锁芯', category: '五金辅料', spec: 'C 级防盗', unit: '套', stock: 9, threshold: 4, price: 66, updatedAt: F.daysAgo(-1, 16, 0) },
      { id: 12, code: 'WT-012', name: 'LED 灯泡 12W', category: '照明灯具', spec: 'E27 白光', unit: '只', stock: 60, threshold: 20, price: 9, updatedAt: F.daysAgo(-1, 17, 0) }
    ]

    const stockFlows = [
      { id: 1, itemId: 1, itemName: '进水软管', type: 'in', qty: 20, operatorName: '王芳', relatedOrderNo: '', note: '季度采购入库', time: F.daysAgo(-8, 9, 0) },
      { id: 2, itemId: 1, itemName: '进水软管', type: 'out', qty: -1, operatorName: '张建国', relatedOrderNo: repairOrders[5].orderNo, note: '工单领用', time: F.daysAgo(-5, 15, 40) },
      { id: 3, itemId: 2, itemName: '燃气软管', type: 'out', qty: -1, operatorName: '刘强', relatedOrderNo: repairOrders[6].orderNo, note: '工单领用', time: F.daysAgo(-4, 10, 40) },
      { id: 4, itemId: 5, itemName: 'LED 感应灯', type: 'out', qty: -4, operatorName: '刘强', relatedOrderNo: repairOrders[4].orderNo, note: '工单领用', time: F.daysAgo(-6, 10, 30) },
      { id: 5, itemId: 10, itemName: '盖板 600×400', type: 'out', qty: -1, operatorName: '陈刚', relatedOrderNo: repairOrders[7].orderNo, note: '工单领用', time: F.daysAgo(-3, 11, 0) },
      { id: 6, itemId: 3, itemName: '铜芯电线 2.5mm²', type: 'in', qty: 10, operatorName: '王芳', relatedOrderNo: '', note: '采购入库', time: F.daysAgo(-7, 10, 0) },
      { id: 7, itemId: 12, itemName: 'LED 灯泡 12W', type: 'check', qty: -2, operatorName: '王芳', relatedOrderNo: '', note: '月盘点盘亏调整', time: F.daysAgo(-2, 9, 30) }
    ]

    // 排班：未来 7 天 × 3 班
    const schedules = []
    const workerPool = [
      { workerId: 1, name: '张建国', phone: '13800000003' },
      { workerId: 2, name: '刘强', phone: '13800000004' },
      { workerId: 3, name: '陈刚', phone: '13800000005' }
    ]
    for (let d = 0; d <= 7; d++) {
      const date = new Date()
      date.setDate(date.getDate() + d)
      const dateStr = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
      ;[0, 1, 2].forEach((wi) => {
        const w = workerPool[(d + wi) % workerPool.length]
        schedules.push({
          id: schedules.length + 1,
          workerId: w.workerId,
          workerName: w.name,
          date: dateStr,
          shift: ['MORNING', 'EVENING', 'NIGHT'][wi % 3],
          phone: w.phone,
          note: '',
          adjusted: d === 1 && wi === 1
        })
      })
    }

    const notices = [
      { id: 1, title: '关于小区消防年检停水测试的通知', content: '本周六 14:00-16:00 将进行消防管道测试，期间 3 号楼下水区可能水压偏低，请业主提前储水备用。', time: F.daysAgo(-2, 8, 30), top: true },
      { id: 2, title: '电梯年度检修计划（11 月）', content: '1 号楼电梯将于本月 20 日-22 日轮流检修，每部停运约半天，请合理安排出行。', time: F.daysAgo(-5, 10, 0), top: false },
      { id: 3, title: '业主报修服务升级公告', content: '线上报修系统已上线，支持故障照片上传与进度实时查询；突发情况（水管爆裂/电梯困人等）请优先拨打应急热线。', time: F.daysAgo(-10, 9, 0), top: false }
    ]

    const urgentLevels = [
      { key: 'URGENT', label: '特急', color: '#e02020', responseHours: 1, desc: '水管爆裂、电梯困人、漏电等危及人身/财产安全的突发情况', enabled: true },
      { key: 'EMERGENCY', label: '紧急', color: '#f56c6c', responseHours: 4, desc: '影响正常生活秩序的故障（停水停电、大面积漏水等）', enabled: true },
      { key: 'NORMAL', label: '一般', color: '#64748b', responseHours: 24, desc: '一般性维修需求，按正常排班处理', enabled: true }
    ]

    return {
      version: 1,
      users, workers, owners, repairOrders, repairArchives, evaluations,
      warehouseItems, stockFlows, schedules, notices, urgentLevels,
      sequence: {
        repairOrders: repairOrders.length, repairArchives: repairArchives.length,
        evaluations: evaluations.length, stockFlows: stockFlows.length,
        notices: notices.length, schedules: schedules.length, users: users.length,
        warehouseItems: warehouseItems.length, owners: owners.length
      }
    }
  }

  /** 随机报修单（演示用） */
  function randomOrder(owner) {
    const created = F.daysAgo(F.rand(0, 5), F.rand(8, 20), F.rand(0, 59))
    const b = window.HL.pick(D.buildings)
    return {
      id: 0,
      ownerId: owner.id,
      ownerName: owner.name,
      building: b.id,
      room: `${b.name}${F.rand(1, b.units)}单元${String(F.rand(1, b.floors)).padStart(3, '0')}室`,
      faultType: window.HL.pick(D.faultTypes),
      description: '演示数据：' + window.HL.pick(['设备老化需要更换', '使用中突然故障，影响正常生活', '公共区域设施损坏，存在安全隐患']),
      photos: [],
      priority: 0,
      status: 0,
      draft: false,
      createdAt: created,
      log: [{ time: created, action: '提交报修', by: owner.name, note: '系统自动记录' }]
    }
  }

  window.HL = window.HL || {}
  Object.assign(window.HL, {
    SEED: createSeed,
    randomOrder,
    DEMO_ACCOUNTS,
    PHOTOS
  })
})(window)
;
/* ---------- assets/js/mock/db.js ---------- */
/*!
 * 内存数据库（模拟 MySQL）：单例 + localStorage 持久化
 * 所有集合读写必须经过本模块，保证刷新后演示数据不丢失
 */
(function (window) {
  'use strict'
  const store = window.HL.store
  const DB_KEY = 'hly_db'
  const CURRENT_VERSION = 1

  const clone = (v) => (v == null ? v : JSON.parse(JSON.stringify(v)))

  function fresh() {
    const seed = window.HL.SEED()
    store.set(DB_KEY, seed)
    return seed
  }

  function load() {
    const saved = store.get(DB_KEY)
    if (saved && saved.version === CURRENT_VERSION) return saved
    return fresh()
  }

  const db = load()

  const commit = () => store.set(DB_KEY, db)

  const nextId = (key) => {
    const seq = db.sequence || (db.sequence = {})
    seq[key] = (seq[key] || 0) + 1
    return seq[key]
  }

  const findOne = (key, pred) => clone(db[key].find(pred) || null)
  const findMany = (key, pred) => clone(pred ? db[key].filter(pred) : db[key])

  const insert = (key, record) => {
    db[key].push(record)
    commit()
    return clone(record)
  }

  const update = (key, id, patch) => {
    const idx = db[key].findIndex((r) => r.id === id)
    if (idx === -1) return null
    db[key][idx] = Object.assign({}, db[key][idx], patch)
    commit()
    return clone(db[key][idx])
  }

  const remove = (key, id) => {
    const idx = db[key].findIndex((r) => r.id === id)
    if (idx === -1) return false
    db[key].splice(idx, 1)
    commit()
    return true
  }

  /** 重置演示数据 */
  const reset = () => {
    const seed = window.HL.SEED()
    Object.keys(seed).forEach((k) => { db[k] = seed[k] })
    commit()
    return db
  }

  window.HL = window.HL || {}
  Object.assign(window.HL, {
    DB: db,
    db: { commit, nextId, findOne, findMany, insert, update, remove, reset, clone }
  })
})(window)
;
/* ---------- assets/js/api/http.js ---------- */
/*!
 * 请求层封装：Mock（内存库）与真实后端（Servlet /api/*）双模式。
 * USE_MOCK=true  纯前端演示（file:// 直接打开或静态服务器）
 * USE_MOCK=false 对接后端（部署于 Tomcat，页面经 AuthFilter 鉴权）
 * 统一响应结构：{code:0 成功, msg, data}；失败抛 BizError。
 * v2：非 GET 请求自动携带 X-CSRF-Token（双提交 Cookie），附件上传走 multipart。
 */
(function (window) {
  'use strict'

  const USE_MOCK = false

  class BizError extends Error {
    constructor(message, code) {
      super(message)
      this.code = code || 500
    }
  }

  const delay = (ms) => new Promise((r) => setTimeout(r, ms || 180 + Math.random() * 140))

  /** 把业务处理器包装为 Mock 接口（模拟延迟 + 统一错误） */
  function mock(handler) {
    return async (...args) => {
      await delay()
      try {
        return await handler(...args)
      } catch (err) {
        if (err instanceof BizError) throw err
        throw new BizError(err && err.message ? err.message : '服务器繁忙，请稍后重试', 500)
      }
    }
  }

  /** 接口基址：由 utils.js 推导的 Web 上下文路径（如 /hupan-linyu）；静态/file:// 场景为空串 */
  const API_BASE = (window.HL && window.HL.CTX) || ''

  /**
   * 标量参数接口的参数名映射：页面调用形式为 detail(1) / dutyByDate('2026-01-01') 等，
   * 后端以对象接收，此处统一归一化为 {参数名: 值}，避免后端读不到参数。
   */
  const SCALAR_PARAM = {
    '/api/order/detail': 'id',
    '/api/archive/detail': 'id',
    '/api/schedule/duty': 'date',
    '/api/schedule/mine': 'workerId',
    '/api/dashboard/duty': 'date',
    '/api/user/toggle': 'id'
  }

  function normalizeParams(url, data) {
    const key = SCALAR_PARAM[url]
    if (!key) return data
    if (data === undefined || data === null) {
      const empty = {}
      empty[key] = ''
      return empty
    }
    if (typeof data === 'object') return data
    const wrapped = {}
    wrapped[key] = data
    return wrapped
  }

  /** 读取 CSRF 令牌（登录时后端下发 Cookie） */
  function csrfToken() {
    const m = /(?:^|;\s*)HL_CSRF=([^;]+)/.exec(document.cookie || '')
    return m ? decodeURIComponent(m[1]) : ''
  }

  /** 会话过期统一处理：清本地登录态并跳登录页 */
  function handleUnauthorized() {
    if (window.HL.store && window.HL.rel) {
      window.HL.store.remove('hly_token')
      window.HL.store.remove('hly_user')
      if (!/login\.html$/.test(location.pathname)) {
        const back = encodeURIComponent(location.pathname + location.search)
        location.replace(window.HL.rel('login.html') + '?redirect=' + back)
      }
    }
  }

  /** 真实请求：jQuery $.ajax -> Servlet；POST 走 JSON body，GET 走 query string */
  function realRequest(url, method, data) {
    return new Promise((resolve, reject) => {
      const isGet = (method || 'POST') === 'GET'
      const payload = normalizeParams(url, data)
      const headers = {}
      if (!isGet) {
        const token = csrfToken()
        if (token) headers['X-CSRF-Token'] = token
      }
      $.ajax({
        url: API_BASE + url,
        method: method || 'POST',
        data: isGet ? (payload || {}) : JSON.stringify(payload || {}),
        contentType: isGet ? undefined : 'application/json',
        dataType: 'json',
        timeout: 15000,
        headers: headers
      })
        .done((res) => {
          if (res && res.code === 0) {
            resolve(res.data)
            return
          }
          if (res && res.code === 401) {
            handleUnauthorized()
          }
          reject(new BizError(res && res.msg ? res.msg : '服务器返回错误', res && res.code))
        })
        .fail((xhr) => {
          if (xhr.status === 401) {
            handleUnauthorized()
          }
          reject(new BizError('无法连接服务器（' + xhr.status + '），请确认后端已启动', xhr.status || 0))
        })
    })
  }

  /** 文件上传（multipart）：返回 {id,url,fileName,fileSize} */
  function realUpload(file, bizType, bizId) {
    return new Promise((resolve, reject) => {
      const fd = new FormData()
      fd.append('file', file)
      fd.append('bizType', bizType || 'repair_order')
      if (bizId) fd.append('bizId', String(bizId))
      $.ajax({
        url: API_BASE + '/api/upload',
        method: 'POST',
        data: fd,
        processData: false,
        contentType: false,
        dataType: 'json',
        timeout: 60000,
        headers: { 'X-CSRF-Token': csrfToken() }
      })
        .done((res) => {
          if (res && res.code === 0) resolve(res.data)
          else reject(new BizError(res && res.msg ? res.msg : '上传失败', res && res.code))
        })
        .fail((xhr) => reject(new BizError('上传失败（' + xhr.status + '）', xhr.status || 0)))
    })
  }

  /** 接口工厂：同时注册 Mock 实现与后端路由 */
  function apiFn(url, method, mockHandler) {
    const mockFn = mock(mockHandler)
    return function (data) {
      return USE_MOCK ? mockFn(data) : realRequest(url, method, data)
    }
  }

  /** GET 查询接口（data 作为 query string） */
  function apiGet(url, mockHandler) {
    const mockFn = mock(mockHandler)
    return function (data) {
      return USE_MOCK ? mockFn(data) : realRequest(url, 'GET', data)
    }
  }

  /** 导出下载地址（浏览器直接跳转即触发下载） */
  function exportUrl(path, params) {
    const qs = []
    Object.keys(params || {}).forEach((k) => {
      const v = params[k]
      if (v !== undefined && v !== null && v !== '') {
        qs.push(encodeURIComponent(k) + '=' + encodeURIComponent(v))
      }
    })
    return API_BASE + path + (qs.length ? '?' + qs.join('&') : '')
  }

  window.HL = window.HL || {}
  Object.assign(window.HL, {
    USE_MOCK,
    BizError,
    mock,
    apiFn,
    apiGet,
    realRequest,
    realUpload,
    csrfToken,
    exportUrl
  })
})(window)
;
/* ---------- assets/js/api/auth.js ---------- */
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
;
/* ---------- assets/js/api/public.js ---------- */
/*!
 * 门户公开数据 API：/api/public/*
 * 仅聚合统计与公告，供游客首页使用（无需登录；后端 AuthFilter 白名单放行）。
 * Mock 模式（USE_MOCK=true）下由内存种子数据合成，保证纯前端演示可用。
 */
(function (window) {
  'use strict'
  const { mock, apiFn, apiGet, USE_MOCK } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const SITE = {
    /** 门户数据速览 */
    stats: apiGet('/api/public/stats', () => {
      const orders = DB.repairOrders.filter((o) => !o.draft)
      const done = orders.filter((o) => o.status === 2)
      const onTime = done.filter((o) => {
        const hours = (new Date(o.finishedAt) - new Date(o.createdAt)) / 3600000
        const limit = o.priority >= 2 ? 24 : o.priority === 1 ? 48 : 120
        return hours <= limit
      })
      return {
        totalOrders: orders.length,
        pending: orders.filter((o) => o.status === 0).length,
        pendingUrgent: orders.filter((o) => o.status === 0 && o.priority >= 1).length,
        onTimeRate: done.length ? Math.round((onTime.length / done.length) * 100) : 100,
        lowStockCount: DB.warehouseItems.filter((i) => i.stock <= i.threshold).length,
        todayDuty: DB.schedules.filter((s) => s.date === new Date().toISOString().slice(0, 10)).length
      }
    }),

    /** 门户公告 */
    notices: apiGet('/api/public/notices', () =>
      dbApi.clone(DB.notices.slice().sort((a, b) => (b.top - a.top) || b.time.localeCompare(a.time)))
    )
,

    /** 公开：故障类型与楼栋字典 */
    dict: apiGet('/api/public/dict', () => ({ faultTypes: window.HL.DICT.faultTypes, buildings: window.HL.DICT.buildings })),

    /** 公开：报修模板 */
    templates: apiGet('/api/public/templates', () => []),

    /** 公开：小区平面图数据（各栋报修数 + 责任维修人员） */
    map: apiGet('/api/public/map', () => ({ buildings: [], total: 0 }))
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { site: SITE })
  // 保留 mock 引用以便将来扩展仅在 Mock 模式可用的门户能力
  void mock
  void apiFn
  void USE_MOCK
})(window)
;
/* ---------- assets/js/api/order.js ---------- */
/*!
 * 报修工单 API：提交 / 草稿 / 接单 / 派单 / 状态流转 / 留档与评价关联
 * 状态机：0待处理 → 1处理中 → 2已完成（防重复接单）；列表按“优先级+创建时间”复合排序
 */
(function (window) {
  'use strict'
  const { mock, BizError, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const now = () => new Date().toISOString()

  function enrich(o) {
    return Object.assign({}, o, {
      archive: dbApi.findOne('repairArchives', (a) => a.orderId === o.id),
      evaluation: dbApi.findOne('evaluations', (e) => e.orderId === o.id)
    })
  }

  const ORDER = {
    /** 列表（复合排序：紧急度高在前，同级按创建时间倒序） */
    list: apiGet('/api/order/list', 'GET', ({ status, building, priority, keyword, ownerId, onlyDraft } = {}) => {
      let list = DB.repairOrders.filter((o) => {
        if (ownerId && o.ownerId !== ownerId) return false
        if (status !== undefined && status !== '' && Number(status) !== o.status) return false
        if (building && o.building !== building) return false
        if (priority !== undefined && priority !== '' && Number(priority) !== o.priority) return false
        if (onlyDraft !== undefined && onlyDraft !== '') return Boolean(o.draft) === Boolean(onlyDraft)
        if (keyword) {
          const kw = String(keyword).toLowerCase()
          return [o.orderNo, o.room, o.faultType, o.description, o.ownerName].some((v) => v && String(v).toLowerCase().includes(kw))
        }
        return true
      })
      list.sort((a, b) => b.priority - a.priority || new Date(b.createdAt) - new Date(a.createdAt))
      return dbApi.clone(list.map(enrich))
    }),

    /** 详情 + 操作日志 */
    detail: apiGet('/api/order/detail', 'GET', (id) => {
      const order = dbApi.findOne('repairOrders', (o) => o.id === Number(id))
      if (!order) throw new BizError('工单不存在', 404)
      return enrich(order)
    }),

    /** 业主提交报修 / 保存草稿 */
    submit: apiFn('/api/order/submit', 'POST', (payload) => {
      if (!payload.description || !payload.faultType) throw new BizError('请填写故障类型与描述', 400)
      const owner = dbApi.findOne('owners', (o) => o.id === Number(payload.ownerId))
      if (!owner) throw new BizError('业主信息不存在', 404)
      const isDraft = Boolean(payload.draft)
      const created = now()
      const record = {
        id: dbApi.nextId('repairOrders'),
        ownerId: owner.id,
        ownerName: owner.name,
        building: owner.building,
        room: payload.room || owner.room,
        faultType: payload.faultType,
        description: payload.description,
        photos: payload.photos || [],
        priority: Number(payload.priority != null ? payload.priority : 0),
        status: 0,
        draft: isDraft,
        createdAt: created,
        log: [{ time: created, action: isDraft ? '保存草稿' : '提交报修', by: owner.name, note: '系统自动记录' }]
      }
      DB.repairOrders.push(record)
      dbApi.commit()
      return dbApi.clone(record)
    }),

    /** 演示：一键生成随机报修单 */
    demoCreate: apiFn('/api/order/demoCreate', 'POST', (ownerId) => {
      const owner = dbApi.findOne('owners', (o) => o.id === Number(ownerId)) || {
        id: 1, name: '李明', building: 'B2', room: '2栋3单元1202'
      }
      const record = window.HL.randomOrder(owner)
      record.id = dbApi.nextId('repairOrders')
      record.orderNo = `WO${new Date().getFullYear()}${String(record.createdAt.getMonth ? record.createdAt.getMonth() + 1 : new Date().getMonth() + 1).padStart(2, '0')}${String(record.id).padStart(3, '0')}`
      DB.repairOrders.push(record)
      dbApi.commit()
      return dbApi.clone(record)
    }),

    /** 后勤接单（防重复：仅待处理可接） */
    accept: apiFn('/api/order/accept', 'POST', ({ id, operatorName }) => {
      const order = DB.repairOrders.find((o) => o.id === Number(id))
      if (!order) throw new BizError('工单不存在', 404)
      if (order.draft) throw new BizError('草稿工单不可接单', 409)
      if (order.status !== 0) throw new BizError('仅待处理工单可接单', 409)
      const t = now()
      order.acceptedAt = t
      order.log.push({ time: t, action: '接单', by: operatorName, note: '后勤管理员接单' })
      dbApi.commit()
      return dbApi.clone(order)
    }),

    /** 后勤派单：指派维修人员，工单进入处理中 */
    dispatch: apiFn('/api/order/dispatch', 'POST', ({ id, workerId, operatorName }) => {
      const order = DB.repairOrders.find((o) => o.id === Number(id))
      if (!order) throw new BizError('工单不存在', 404)
      if (order.draft) throw new BizError('草稿工单不可派单', 409)
      if (order.status !== 0) throw new BizError('仅待处理工单可派单', 409)
      const worker = dbApi.findOne('workers', (w) => w.id === Number(workerId))
      if (!worker) throw new BizError('维修人员不存在', 404)
      const t = now()
      order.status = 1
      order.assignedWorkerId = worker.id
      order.assignedWorkerName = worker.name
      order.dispatchedAt = t
      order.log.push({ time: t, action: '派单', by: operatorName, note: '指派维修人员：' + worker.name })
      dbApi.commit()
      return dbApi.clone(order)
    }),

    /** 维修人员：开始处理 */
    startWork: apiFn('/api/order/start', 'POST', ({ id, workerName }) => {
      const order = DB.repairOrders.find((o) => o.id === Number(id))
      if (!order) throw new BizError('工单不存在', 404)
      if (order.status !== 1) throw new BizError('仅处理中工单可开始维修', 409)
      const t = now()
      order.startedAt = t
      order.log.push({ time: t, action: '开始处理', by: workerName, note: '上门维修' })
      dbApi.commit()
      return dbApi.clone(order)
    }),

    /** 维修人员：完成维修 → 自动生成留档 + 领用物资扣库存（事务模拟） */
    complete: apiFn('/api/order/complete', 'POST', ({ id, workerId, content, materials }) => {
      const order = DB.repairOrders.find((o) => o.id === Number(id))
      if (!order) throw new BizError('工单不存在', 404)
      if (order.status !== 1) throw new BizError('仅处理中工单可完成维修', 409)
      const worker = dbApi.findOne('workers', (w) => w.id === Number(workerId))
      const t = now()
      const stocks = materials || []
      // 1) 校验并扣减库存（事务语义：任一失败则整体失败）
      for (const m of stocks) {
        const item = DB.warehouseItems.find((it) => it.id === Number(m.itemId))
        if (!item) throw new BizError(`物资「${m.name}」不存在`, 404)
        if (item.stock < Number(m.qty)) throw new BizError(`物资「${item.name}」库存不足（当前 ${item.stock}${item.unit}）`, 409)
      }
      const flowLog = []
      for (const m of stocks) {
        const item = DB.warehouseItems.find((it) => it.id === Number(m.itemId))
        item.stock -= Number(m.qty)
        item.updatedAt = t
        const flow = {
          id: dbApi.nextId('stockFlows'), itemId: item.id, itemName: item.name,
          type: 'out', qty: -Number(m.qty),
          operatorName: worker ? worker.name : '维修人员',
          relatedOrderNo: order.orderNo, note: '工单领用出库', time: t
        }
        DB.stockFlows.push(flow)
        flowLog.push(flow)
      }
      // 2) 状态流转
      order.status = 2
      order.finishedAt = t
      order.log.push({ time: t, action: '完成维修', by: worker ? worker.name : '维修人员', note: '维修结果已归档' })
      // 3) 生成留档
      const archive = {
        id: dbApi.nextId('repairArchives'),
        orderId: order.id, orderNo: order.orderNo,
        workerId: worker ? worker.id : null, workerName: worker ? worker.name : '维修人员',
        content, materials: stocks.map((m) => ({ itemId: Number(m.itemId), name: m.name, qty: Number(m.qty) })),
        repairTime: t, photos: []
      }
      DB.repairArchives.push(archive)
      order.archiveId = archive.id
      dbApi.commit()
      return { order: dbApi.clone(order), archive: dbApi.clone(archive), flows: dbApi.clone(flowLog) }
    }),

    /** 工单操作日志（时间线） */
    logs: mock((id) => {
      const order = dbApi.findOne('repairOrders', (o) => o.id === Number(id))
      return order ? dbApi.clone(order.log || []) : []
    }),

    /** 各楼栋报修数（看板） */
    statsByBuilding: apiGet('/api/order/building', 'GET', () => {
      const map = {}
      DB.repairOrders.filter((o) => !o.draft).forEach((o) => { map[o.building] = (map[o.building] || 0) + 1 })
      return map
    }),

    /** 待处理紧急工单（首页置顶） */
    urgentPending: apiGet('/api/order/urgent', 'GET', () =>
      dbApi.clone(DB.repairOrders.filter((o) => !o.draft && o.status === 0 && o.priority >= 1).sort((a, b) => b.priority - a.priority || new Date(a.createdAt) - new Date(b.createdAt)))
    )
,

    /** 编辑草稿（仅本人未提交草稿） */
    updateDraft: apiFn('/api/order/updateDraft', 'POST', (payload) => {
      const o = DB.repairOrders.find((x) => x.id === Number(payload.id))
      if (!o || !o.draft) throw new BizError('仅可编辑未提交的草稿', 409)
      o.room = payload.room; o.faultType = payload.faultType
      o.description = payload.description; o.priority = Number(payload.priority) || 0
      dbApi.commit()
      return dbApi.clone(o)
    }),

    /** 草稿转正式提交 */
    submitDraft: apiFn('/api/order/submitDraft', 'POST', (payload) => {
      const o = DB.repairOrders.find((x) => x.id === Number(payload.id))
      if (!o || !o.draft) throw new BizError('仅可提交未提交的草稿', 409)
      o.draft = false
      dbApi.commit()
      return dbApi.clone(o)
    }),

    /** 取消工单（业主/后勤） */
    cancel: apiFn('/api/order/cancel', 'POST', (payload) => {
      const o = DB.repairOrders.find((x) => x.id === Number(payload.id))
      if (!o || o.status === 2) throw new BizError('该工单不可取消', 409)
      o.status = 3
      o.cancelReason = payload.reason
      o.cancelAt = new Date().toISOString()
      dbApi.commit()
      return '工单已取消'
    }),

    /** 转派（后勤） */
    reassign: apiFn('/api/order/reassign', 'POST', (payload) => {
      const o = DB.repairOrders.find((x) => x.id === Number(payload.id))
      if (!o || o.status !== 1) throw new BizError('仅处理中工单可转派', 409)
      const w = dbApi.findOne('workers', (x) => x.id === Number(payload.workerId))
      o.assignedWorkerId = w.id
      o.assignedWorkerName = w.name
      dbApi.commit()
      return '转派成功'
    }),

    /** 接线员代报：按业主档案生成工单，可自动派单 */
    dispatcherSubmit: apiFn('/api/order/dispatcherSubmit', 'POST', (payload) => {
      const owner = dbApi.findOne('owners', (o) => o.id === Number(payload.ownerId))
      if (!owner) throw new BizError('业主不存在', 404)
      const now = new Date().toISOString()
      const record = {
        id: dbApi.nextId('repairOrders'),
        orderNo: 'WO' + Date.now(),
        ownerId: owner.id, ownerName: owner.name, building: owner.building, room: payload.room || owner.room,
        faultType: payload.faultType, description: payload.description, photos: [],
        priority: Number(payload.priority) || 0, status: 0, draft: false, createdAt: now,
        log: [{ time: now, action: '接线员代报', by: '接线员', note: '来源：业主电话报修' }]
      }
      DB.repairOrders.push(record)
      dbApi.commit()
      return { order: dbApi.clone(record) }
    }),

    /** 自动接单 + 派单（单条） */
    autoDispatch: apiFn('/api/order/autoDispatch', 'POST', (payload) => {
      const o = DB.repairOrders.find((x) => x.id === Number(payload.id))
      if (!o) throw new BizError('工单不存在', 404)
      if (o.status !== 0) throw new BizError('仅待处理工单可自动派单', 409)
      const w = DB.workers[0]
      if (!w) throw new BizError('暂无可用维修人员', 409)
      o.status = 1
      o.assignedWorkerId = w.id
      o.assignedWorkerName = w.name
      dbApi.commit()
      return { orderId: o.id, orderNo: o.orderNo, workerId: w.id, workerName: w.name, strategy: '工种匹配优先 + 当班优先 + 在手工单最少' }
    }),

    /** 一键自动派单（全部待处理） */
    autoDispatchAll: apiFn('/api/order/autoDispatchAll', 'POST', () => ({ total: 0, dispatched: 0, failed: 0, details: [] })),

    /** 业主检索（接线员代报用） */
    owners: apiGet('/api/order/owners', (payload) => {
      const kw = (payload && payload.keyword) || ''
      return dbApi.clone(DB.owners.filter((o) => !kw || (o.name + o.room + o.phone).indexOf(kw) > -1))
    }),

    /** 业主确认验收（v5） */
    ownerAccept: apiFn('/api/order/ownerAccept', 'POST', (payload) => ({ id: payload.id, ownerAccepted: 1, message: '已确认验收' })),

    /** 业主申请返修（v5）：生成关联的返修工单 */
    ownerRework: apiFn('/api/order/ownerRework', 'POST', (payload) => ({ id: payload.id, ownerAccepted: 2, reworkOrderId: 0, message: '返修申请已提交' })),

    /** 派单推荐：按工种匹配 + 在手工单数 */
    workers: apiGet('/api/order/workers', () => {
      const inHand = {}
      DB.repairOrders.filter((o) => o.status === 1 && o.assignedWorkerId).forEach((o) => {
        inHand[o.assignedWorkerId] = (inHand[o.assignedWorkerId] || 0) + 1
      })
      return dbApi.clone(DB.workers.map((w) => ({
        id: w.id, name: w.name, trade: w.trade, phone: w.phone,
        inHand: inHand[w.id] || 0, match: false
      })))
    })
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { order: ORDER })
})(window)
;
/* ---------- assets/js/api/worker.js ---------- */
/*!
 * 维修人员基础数据 API：/api/worker/*
 * - list  维修人员列表（派单、排班下拉）
 * - me    当前登录维修人员档案
 * - items 可领用物资（含库存，维修领料用）
 * Mock 模式由内存种子数据合成，保证纯前端演示可用。
 */
(function (window) {
  'use strict'
  const { apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const WORKER = {
    list: apiGet('/api/worker/list', () => dbApi.clone(DB.workers)),

    me: apiGet('/api/worker/me', () => {
      const user = window.HL.currentUser() || {}
      return dbApi.clone(DB.workers.find((w) => w.userId === user.id) || null)
    }),

    items: apiGet('/api/worker/items', () =>
      dbApi.clone(DB.warehouseItems.map((it) => ({
        id: it.id, name: it.name, spec: it.spec, unit: it.unit, stock: it.stock
      })))
    )
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { worker: WORKER })
})(window)
;
/* ---------- assets/js/api/warehouse.js ---------- */
/*!
 * 仓库与库存 API：物资档案 / 进货记录 / 领用记录 / 库存预警 / 入库出库盘点
 */
(function (window) {
  'use strict'
  const { mock, BizError, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const now = () => new Date().toISOString()

  const WAREHOUSE = {
    /** 物资列表（类别/关键字/仅预警） */
    listItems: apiGet('/api/warehouse/items', 'GET', ({ category, keyword, onlyWarning } = {}) => {
      let list = DB.warehouseItems.filter((it) => {
        if (category && it.category !== category) return false
        if (keyword) {
          const kw = String(keyword).toLowerCase()
          return [it.name, it.code, it.spec].some((v) => v && String(v).toLowerCase().includes(kw))
        }
        return true
      })
      if (onlyWarning) list = list.filter((it) => it.stock <= it.threshold)
      return dbApi.clone(list)
    }),

    /** 物资类别去重 */
    categories: apiGet('/api/warehouse/categories', 'GET', () => [...new Set(DB.warehouseItems.map((i) => i.category))]),

    /** 新增物资 */
    createItem: apiFn('/api/warehouse/save', 'POST', (payload) => {
      if (!payload.name) throw new BizError('物资名称不能为空', 400)
      const item = {
        id: dbApi.nextId('warehouseItems'),
        code: payload.code || 'WT-' + String(DB.warehouseItems.length + 1).padStart(3, '0'),
        name: payload.name,
        category: payload.category || '其他',
        spec: payload.spec || '-',
        unit: payload.unit || '件',
        stock: Number(payload.stock) || 0,
        threshold: Number(payload.threshold) || 0,
        price: Number(payload.price) || 0,
        updatedAt: now()
      }
      DB.warehouseItems.push(item)
      dbApi.commit()
      return dbApi.clone(item)
    }),

    /** 编辑物资档案 */
    updateItem: apiFn('/api/warehouse/save', 'POST', ({ id, payload }) => {
      const item = DB.warehouseItems.find((i) => i.id === Number(id))
      if (!item) throw new BizError('物资不存在', 404)
      Object.assign(item, payload, { updatedAt: now() })
      dbApi.commit()
      return dbApi.clone(item)
    }),

    /** 库存预警 */
    warnings: apiGet('/api/warehouse/warnings', 'GET', () => dbApi.clone(DB.warehouseItems.filter((i) => i.stock <= i.threshold))),

    /** 出入库流水分页 */
    flows: apiGet('/api/warehouse/flows', 'GET', ({ type, keyword, page = 1, pageSize = 10 } = {}) => {
      let list = DB.stockFlows.filter((f) => {
        if (type && f.type !== type) return false
        if (keyword) {
          const kw = String(keyword).toLowerCase()
          return [f.itemName, f.operatorName, f.relatedOrderNo, f.note].some((v) => v && String(v).toLowerCase().includes(kw))
        }
        return true
      })
      list.sort((a, b) => new Date(b.time) - new Date(a.time))
      const total = list.length
      const start = (page - 1) * pageSize
      return { list: dbApi.clone(list.slice(start, start + pageSize)), total }
    }),

    /** 进货入库 */
    stockIn: apiFn('/api/warehouse/stockIn', 'POST', ({ itemId, qty, operatorName, note }) => {
      const item = DB.warehouseItems.find((i) => i.id === Number(itemId))
      if (!item) throw new BizError('物资不存在', 404)
      qty = Number(qty)
      if (qty <= 0) throw new BizError('入库数量必须大于 0', 400)
      item.stock += qty
      item.updatedAt = now()
      DB.stockFlows.push({
        id: dbApi.nextId('stockFlows'), itemId: item.id, itemName: item.name,
        type: 'in', qty, operatorName: operatorName || '后勤管理员',
        relatedOrderNo: '', note: note || '进货入库', time: now()
      })
      dbApi.commit()
      return dbApi.clone(Object.assign({}, item, { changedQty: qty }))
    }),

    /** 领用出库（可关联工单） */
    stockOut: apiFn('/api/warehouse/stockOut', 'POST', ({ itemId, qty, operatorName, relatedOrderNo, note }) => {
      const item = DB.warehouseItems.find((i) => i.id === Number(itemId))
      if (!item) throw new BizError('物资不存在', 404)
      qty = Number(qty)
      if (qty <= 0) throw new BizError('出库数量必须大于 0', 400)
      if (item.stock < qty) throw new BizError(`库存不足：${item.name} 当前仅 ${item.stock}${item.unit}`, 409)
      item.stock -= qty
      item.updatedAt = now()
      DB.stockFlows.push({
        id: dbApi.nextId('stockFlows'), itemId: item.id, itemName: item.name,
        type: 'out', qty: -qty, operatorName: operatorName || '后勤管理员',
        relatedOrderNo: relatedOrderNo || '', note: note || '领用出库', time: now()
      })
      dbApi.commit()
      return dbApi.clone(Object.assign({}, item, { changedQty: qty }))
    }),

    /** 盘点调整（盘盈/盘亏） */
    stockCheck: apiFn('/api/warehouse/stockCheck', 'POST', ({ itemId, actualStock, operatorName, note }) => {
      const item = DB.warehouseItems.find((i) => i.id === Number(itemId))
      if (!item) throw new BizError('物资不存在', 404)
      const diff = Number(actualStock) - item.stock
      if (diff === 0) throw new BizError('盘点数量与账面一致，无需调整', 400)
      item.stock = Number(actualStock)
      item.updatedAt = now()
      DB.stockFlows.push({
        id: dbApi.nextId('stockFlows'), itemId: item.id, itemName: item.name,
        type: 'check', qty: diff, operatorName: operatorName || '后勤管理员',
        relatedOrderNo: '', note: note || (diff > 0 ? '盘点盘盈调整' : '盘点盘亏调整'), time: now()
      })
      dbApi.commit()
      return dbApi.clone(Object.assign({}, item, { changedQty: diff }))
    })
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { warehouse: WAREHOUSE })
})(window)
;
/* ---------- assets/js/api/archive.js ---------- */
/*!
 * 维修留档 API：每笔维修归档，可按楼栋/时间/工单号/维修人检索
 */
(function (window) {
  'use strict'
  const { mock, BizError, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const ARCHIVE = {
    /** 留档检索 */
    list: apiGet('/api/archive/list', 'GET', ({ building, startDate, endDate, keyword, page = 1, pageSize = 8 } = {}) => {
      let list = DB.repairArchives.map((a) => {
        const order = dbApi.findOne('repairOrders', (o) => o.id === a.orderId)
        return Object.assign({}, a, {
          building: order ? order.building : '',
          room: order ? order.room : '',
          faultType: order ? order.faultType : ''
        })
      })
      list = list.filter((a) => {
        if (building && a.building !== building) return false
        if (startDate && a.repairTime < new Date(startDate).toISOString()) return false
        if (endDate) {
          const end = new Date(endDate)
          end.setHours(23, 59, 59, 999)
          if (a.repairTime > end.toISOString()) return false
        }
        if (keyword) {
          const kw = String(keyword).toLowerCase()
          return [a.orderNo, a.workerName, a.content, a.building, a.room].some((v) => v && String(v).toLowerCase().includes(kw))
        }
        return true
      })
      list.sort((a, b) => new Date(b.repairTime) - new Date(a.repairTime))
      const total = list.length
      const start = (page - 1) * pageSize
      return { list: dbApi.clone(list.slice(start, start + pageSize)), total }
    }),

    /** 留档详情 */
    detail: apiGet('/api/archive/detail', 'GET', (id) => {
      const archive = dbApi.findOne('repairArchives', (a) => a.id === Number(id))
      if (!archive) throw new BizError('留档不存在', 404)
      const order = dbApi.findOne('repairOrders', (o) => o.id === archive.orderId)
      return dbApi.clone(Object.assign({}, archive, {
        building: order ? order.building : '',
        room: order ? order.room : '',
        faultType: order ? order.faultType : '',
        description: order ? order.description : ''
      }))
    }),

    /** 按工单查留档 */
    byOrder: mock((orderId) =>
      dbApi.clone(DB.repairArchives.find((a) => a.orderId === Number(orderId)) || null)
    )
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { archive: ARCHIVE })
})(window)
;
/* ---------- assets/js/api/evaluation.js ---------- */
/*!
 * 业主评价 API：星级评分 + 文字；后台统计平均分/满意度；低分触发回访整改
 */
(function (window) {
  'use strict'
  const { mock, BizError, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const now = () => new Date().toISOString()

  const EVALUATION = {
    /** 业主提交评价（仅已完成且未评价） */
    submit: apiFn('/api/evaluation/submit', 'POST', ({ orderId, ownerName, score, content }) => {
      const order = dbApi.findOne('repairOrders', (o) => o.id === Number(orderId))
      if (!order) throw new BizError('工单不存在', 404)
      if (order.status !== 2) throw new BizError('仅已完成的工单可评价', 409)
      if (DB.evaluations.some((e) => e.orderId === order.id)) throw new BizError('该工单已评价', 409)
      score = Number(score)
      if (score < 1 || score > 5) throw new BizError('评分范围 1-5 星', 400)
      const record = {
        id: dbApi.nextId('evaluations'),
        orderId: order.id,
        orderNo: order.orderNo,
        ownerName,
        score,
        content: content || '',
        time: now(),
        followUp: score <= 2,
        followUpNote: score <= 2 ? '低分评价已自动触发回访整改流程，请后勤管理员跟进' : ''
      }
      DB.evaluations.push(record)
      dbApi.commit()
      return dbApi.clone(record)
    }),

    /** 后台评价列表 */
    list: apiGet('/api/evaluation/list', 'GET', ({ minScore, keyword, page = 1, pageSize = 8 } = {}) => {
      let list = DB.evaluations.map((e) => {
        const order = dbApi.findOne('repairOrders', (o) => o.id === e.orderId)
        return Object.assign({}, e, { building: order ? order.building : '', room: order ? order.room : '' })
      })
      list = list.filter((e) => {
        if (minScore !== undefined && minScore !== '' && e.score < Number(minScore)) return false
        if (keyword) {
          const kw = String(keyword).toLowerCase()
          return [e.ownerName, e.content, e.orderNo].some((v) => v && String(v).toLowerCase().includes(kw))
        }
        return true
      })
      list.sort((a, b) => new Date(b.time) - new Date(a.time))
      const total = list.length
      const start = (page - 1) * pageSize
      return { list: dbApi.clone(list.slice(start, start + pageSize)), total }
    }),

    /** 统计：平均分 / 满意度 / 星级分布 / 待回访数 */
    stats: apiGet('/api/evaluation/stats', 'GET', () => {
      const all = DB.evaluations
      const avg = all.length ? all.reduce((s, e) => s + e.score, 0) / all.length : 0
      const satisfied = all.filter((e) => e.score >= 4).length
      const distribution = {}
      ;[1, 2, 3, 4, 5].forEach((s) => { distribution[s] = all.filter((e) => e.score === s).length })
      return {
        total: all.length,
        avg: Math.round(avg * 10) / 10,
        satisfactionRate: all.length ? Math.round((satisfied / all.length) * 100) : 0,
        distribution,
        followUps: all.filter((e) => e.followUp).length
      }
    }),

    /** 后勤回访整改处理 */
    handleFollowUp: apiFn('/api/evaluation/followup', 'POST', ({ id, note }) => {
      const rec = DB.evaluations.find((e) => e.id === Number(id))
      if (!rec) throw new BizError('评价不存在', 404)
      dbApi.update('evaluations', rec.id, { followUp: false, followUpNote: note || '已完成回访整改' })
      return dbApi.clone(rec)
    })
,

    /** 评价申诉（维修人员/后勤） */
    appeal: apiFn('/api/evaluation/appeal', 'POST', () => '申诉已提交'),

    /** 申诉列表 */
    appealList: apiGet('/api/evaluation/appealList', () => ({ list: [] })),

    /** 处理申诉（status: 1受理 / 2驳回） */
    appealHandle: apiFn('/api/evaluation/appealHandle', 'POST', () => '已处理'),

    /** 追加回访记录 */
    followUpAdd: apiFn('/api/evaluation/followupAdd', 'POST', () => '回访记录已保存'),

    /** 查询某评价的回访记录 */
    followUps: apiGet('/api/evaluation/followups', () => [])
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { evaluation: EVALUATION })
})(window)
;
/* ---------- assets/js/api/schedule.js ---------- */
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
;
/* ---------- assets/js/api/priority.js ---------- */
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
;
/* ---------- assets/js/api/user.js ---------- */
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
;
/* ---------- assets/js/api/dashboard.js ---------- */
/*!
 * 看板统计 API：聚合各业务域数据，供 ECharts 展示
 */
(function (window) {
  'use strict'
  const { mock, apiFn, apiGet } = window.HL
  const dbApi = window.HL.db
  const DB = window.HL.DB

  const DASHBOARD = {
    /** 汇总卡片 */
    summary: apiGet('/api/dashboard/summary', 'GET', () => {
      const orders = DB.repairOrders.filter((o) => !o.draft)
      const done = orders.filter((o) => o.status === 2)
      const onTime = done.filter((o) => {
        const hours = (new Date(o.finishedAt) - new Date(o.createdAt)) / 3600000
        const limit = o.priority >= 2 ? 24 : o.priority === 1 ? 48 : 120
        return hours <= limit
      })
      return {
        totalOrders: orders.length,
        pending: orders.filter((o) => o.status === 0).length,
        processing: orders.filter((o) => o.status === 1).length,
        done: done.length,
        totalArchives: DB.repairArchives.length,
        pendingUrgent: orders.filter((o) => o.status === 0 && o.priority >= 1).length,
        onTimeRate: done.length ? Math.round((onTime.length / done.length) * 100) : 100,
        lowStockCount: DB.warehouseItems.filter((i) => i.stock <= i.threshold).length,
        todayDuty: DB.schedules.filter((s) => s.date === new Date().toISOString().slice(0, 10)).length
      }
    }),

    /** 各楼栋报修数量 */
    byBuilding: apiGet('/api/dashboard/building', 'GET', () => {
      const map = {}
      DB.repairOrders.filter((o) => !o.draft).forEach((o) => { map[o.building] = (map[o.building] || 0) + 1 })
      return map
    }),

    /** 最近 7 天工单趋势 */
    trend: apiGet('/api/dashboard/trend', 'GET', () => {
      const days = []
      const counts = []
      for (let i = 6; i >= 0; i--) {
        const d = new Date()
        d.setDate(d.getDate() - i)
        days.push(`${d.getMonth() + 1}/${d.getDate()}`)
        const iso = d.toISOString().slice(0, 10)
        counts.push(DB.repairOrders.filter((o) => !o.draft && o.createdAt.slice(0, 10) === iso).length)
      }
      return { days, counts }
    }),

    /** 工单状态分布 */
    statusDist: apiGet('/api/dashboard/statusDist', 'GET', () => {
      const list = DB.repairOrders.filter((o) => !o.draft)
      return [
        { name: '待处理', value: list.filter((o) => o.status === 0).length },
        { name: '处理中', value: list.filter((o) => o.status === 1).length },
        { name: '已完成', value: list.filter((o) => o.status === 2).length }
      ]
    }),

    /** 评价星级分布 */
    evalDist: apiGet('/api/dashboard/evalDist', 'GET', () => {
      const dist = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 }
      DB.evaluations.forEach((e) => { dist[e.score] += 1 })
      return [1, 2, 3, 4, 5].map((s) => ({ name: `${s} 星`, value: dist[s] }))
    }),

    /** 维修人员工单量排行 */
    workerRank: apiGet('/api/dashboard/workerRank', 'GET', () => {
      const map = {}
      DB.repairOrders.filter((o) => o.assignedWorkerName).forEach((o) => {
        map[o.assignedWorkerName] = (map[o.assignedWorkerName] || 0) + 1
      })
      return Object.entries(map).map(([name, value]) => ({ name, value }))
    }),

    /** 待处理紧急工单 */
    urgentPending: apiGet('/api/dashboard/urgent', 'GET', () =>
      dbApi.clone(DB.repairOrders.filter((o) => !o.draft && o.status === 0 && o.priority >= 1).sort((a, b) => b.priority - a.priority || new Date(a.createdAt) - new Date(b.createdAt)))
    ),

    /** 当班维修人员 */
    onDutyWorkers: apiGet('/api/dashboard/duty', 'GET', (date) => {
      const key = date || new Date().toISOString().slice(0, 10)
      return dbApi.clone(DB.schedules.filter((s) => s.date === key).map((s) => s.workerName))
    }),

    /** 库存预警简表 */
    lowStock: apiGet('/api/dashboard/lowStock', 'GET', () =>
      dbApi.clone(DB.warehouseItems.filter((i) => i.stock <= i.threshold).sort((a, b) => a.stock / a.threshold - b.stock / b.threshold))
    )
,

    /** 维修人员绩效报表（完成量/平均工时/及时率/评分/回访） */
    workerReport: apiGet('/api/dashboard/workerReport', () => [])
, 

    /** 平台运行态势（v5）：设备/巡检/消防/电梯/保安/车辆/绿化/证书 */
    platform: apiGet('/api/dashboard/platform', 'GET', () => ({}))
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { dashboard: DASHBOARD })
})(window)
;
/* ---------- assets/js/api/message.js ---------- */
/*!
 * 站内消息 API：/api/message/{list|unread|read|readAll}
 * 接收人一律由后端从 Session 取，前端不传 recipientId。
 */
(function (window) {
  'use strict'
  const { apiGet, apiFn, mock } = window.HL

  const MESSAGE = {
    /** 消息列表（unread 为 true 时只看未读） */
    list: apiGet('/api/message/list', () => ({ list: [], total: 0, unread: 0 })),

    /** 未读数（顶栏铃铛） */
    unread: apiGet('/api/message/unread', () => ({ unread: 0 })),

    /** 标记单条已读 */
    read: apiFn('/api/message/read', 'POST', () => '已读'),

    /** 全部已读 */
    readAll: apiFn('/api/message/readAll', 'POST', () => '已全部标为已读')
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { message: MESSAGE })
  void mock
})(window)
;
/* ---------- assets/js/api/dict.js ---------- */
/*!
 * 字典与报修模板 API：
 * - /api/dict/{all|save|delete}：登录用户读取，系统管理员维护
 * - /api/public/{dict|templates}：公开读取（注册页/报修页）
 */
(function (window) {
  'use strict'
  const { apiGet, apiFn, apiFn: _apiFn } = window.HL

  const DICT_API = {
    /** 全量字典（故障类型 / 楼栋 / 明细） */
    all: apiGet('/api/dict/all', () => ({ faultTypes: window.HL.DICT.faultTypes, buildings: window.HL.DICT.buildings, items: [] })),

    /** 保存字典项（id 为空则新增） */
    save: apiFn('/api/dict/save', 'POST', (payload) => payload),

    /** 删除字典项 */
    remove: apiFn('/api/dict/delete', 'POST', (payload) => '已删除'),

    /** 公开：故障类型与楼栋（注册页、报修页） */
    publicAll: apiGet('/api/public/dict', () => ({ faultTypes: window.HL.DICT.faultTypes, buildings: window.HL.DICT.buildings })),

    /** 公开：报修模板（可按故障类型过滤） */
    templates: apiGet('/api/public/templates', () => [])
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { dict: DICT_API })
  void _apiFn
})(window)
;
/* ---------- assets/js/api/upload.js ---------- */
/*!
 * 附件上传 API：POST /api/upload（multipart）
 * 返回 {id, url, fileName, fileSize}；url 需经 HL.fileUrl() 拼接上下文前缀后访问。
 */
(function (window) {
  'use strict'
  const { BizError, USE_MOCK, realUpload } = window.HL

  const UPLOAD = {
    /**
     * 上传文件
     * @param {File} file
     * @param {string} bizType repair_order / archive / notice
     * @param {number} [bizId]
     */
    upload: function (file, bizType, bizId) {
      if (!file) return Promise.reject(new BizError('未选择文件'))
      if (file.size > 10 * 1024 * 1024) return Promise.reject(new BizError('文件超过 10MB 限制'))
      if (USE_MOCK) {
        return new Promise((resolve) => {
          const reader = new FileReader()
          reader.onload = (e) => resolve({
            id: Date.now() % 100000, url: e.target.result, fileName: file.name, fileSize: file.size
          })
          reader.readAsDataURL(file)
        })
      }
      return realUpload(file, bizType, bizId)
    }
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { upload: UPLOAD })
})(window)
;
/* ---------- assets/js/api/facility.js ---------- */
/*!
 * 设施设备模块 API：设备台账 / 巡检计划与记录 / 消防安全 / 电梯年检 / 维保工单
 * 所有接口均在 /api/facility/* 下；写操作使用 apiFn（POST JSON），查询使用 apiGet。
 * 同时提供分组调用（HL.api.facility.equipment.list）与扁平别名（HL.api.facility.equipmentList）。
 */
(function (window) {
  'use strict'

  const { apiGet, apiFn } = window.HL

  // ---------- 设备台账 ----------
  const EQUIPMENT = {
    list: apiGet('/api/facility/equipment/list', () => []),
    save: apiFn('/api/facility/equipment/save', 'POST', () => null),
    remove: apiFn('/api/facility/equipment/delete', 'POST', () => null),
    /** 由设备一键生成维保工单 */
    maintain: apiFn('/api/facility/equipment/maintain', 'POST', () => null)
  }

  // ---------- 巡检计划 ----------
  const PLAN = {
    list: apiGet('/api/facility/plan/list', () => []),
    save: apiFn('/api/facility/plan/save', 'POST', () => null),
    remove: apiFn('/api/facility/plan/delete', 'POST', () => null)
  }

  // ---------- 巡检记录 / 巡检台 ----------
  const INSPECTION = {
    list: apiGet('/api/facility/inspection/list', () => []),
    save: apiFn('/api/facility/inspection/save', 'POST', () => null),
    my: apiGet('/api/facility/inspection/my', () => ({ plans: [], records: [], todayCount: 0, overdueCount: 0, completedCount: 0 })),
    remind: apiFn('/api/facility/inspection/remind', 'POST', () => ({ count: 0 }))
  }

  // ---------- 消防安全 ----------
  const FIRE = {
    list: apiGet('/api/facility/fire/list', () => []),
    save: apiFn('/api/facility/fire/save', 'POST', () => null),
    remove: apiFn('/api/facility/fire/delete', 'POST', () => null),
    check: apiFn('/api/facility/fire/check', 'POST', () => null),
    checks: apiGet('/api/facility/fire/checks', () => [])
  }

  // ---------- 电梯年检 / 维保 ----------
  const ELEVATOR = {
    list: apiGet('/api/facility/elevator/list', () => []),
    save: apiFn('/api/facility/elevator/save', 'POST', () => null),
    remove: apiFn('/api/facility/elevator/delete', 'POST', () => null)
  }

  // ---------- 辅助：维修人员下拉（/api/worker/list 仅后勤/系统管理员可访问） ----------
  const WORKER = {
    list: apiGet('/api/facility/worker/list', () => [])
  }

  // ---------- 维保工单 ----------
  const MAINTENANCE = {
    list: apiGet('/api/facility/maintenance/list', () => []),
    save: apiFn('/api/facility/maintenance/save', 'POST', () => null),
    start: apiFn('/api/facility/maintenance/start', 'POST', () => null),
    finish: apiFn('/api/facility/maintenance/finish', 'POST', () => null),
    remove: apiFn('/api/facility/maintenance/delete', 'POST', () => null)
  }

  const FACILITY = {
    overview: apiGet('/api/facility/overview', () => ({})),

    equipment: EQUIPMENT,
    plan: PLAN,
    inspection: INSPECTION,
    fire: FIRE,
    elevator: ELEVATOR,
    maintenance: MAINTENANCE,
    worker: WORKER,

    // 扁平别名，便于页面或其他模块直接调用
    equipmentList: EQUIPMENT.list,
    equipmentSave: EQUIPMENT.save,
    equipmentDelete: EQUIPMENT.remove,
    equipmentMaintain: EQUIPMENT.maintain,
    planList: PLAN.list,
    planSave: PLAN.save,
    planDelete: PLAN.remove,
    inspectionList: INSPECTION.list,
    inspectionSave: INSPECTION.save,
    inspectionMy: INSPECTION.my,
    inspectionRemind: INSPECTION.remind,
    fireList: FIRE.list,
    fireSave: FIRE.save,
    fireDelete: FIRE.remove,
    fireCheck: FIRE.check,
    fireChecks: FIRE.checks,
    elevatorList: ELEVATOR.list,
    elevatorSave: ELEVATOR.save,
    elevatorDelete: ELEVATOR.remove,
    maintenanceList: MAINTENANCE.list,
    maintenanceSave: MAINTENANCE.save,
    maintenanceStart: MAINTENANCE.start,
    maintenanceFinish: MAINTENANCE.finish,
    maintenanceDelete: MAINTENANCE.remove,
    workerList: WORKER.list
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  window.HL.api.facility = FACILITY
})(window)

;
/* ---------- assets/js/api/security.js ---------- */
/*!
 * 保安业务 API：工作台/总览、排班、巡逻点、巡逻记录、访客、事件
 * 真实后端接口：/api/security/*；Mock 处理器按约定占位（USE_MOCK=false）。
 */
(function (window) {
  'use strict'
  var apiGet = window.HL.apiGet
  var apiFn = window.HL.apiFn
  var noop = function () { return null }

  var SECURITY = {
    /** 统计总览：{todayShifts,visitorsToday,visitorsIn,eventsPending,patrolsToday,patrolAbnormal} */
    overview: apiGet('/api/security/overview', noop),

    /** 门岗工作台聚合：今日排班/我的班次/巡逻点/在访访客/待处理事件/今日计数 */
    board: apiGet('/api/security/board', noop),

    /** 保安人员下拉（staff 表）：post=security */
    staffList: apiGet('/api/security/staff/list', noop),
    staff: {
      list: apiGet('/api/security/staff/list', noop)
    },

    shift: {
      list: apiGet('/api/security/shift/list', noop),
      save: apiFn('/api/security/shift/save', 'POST', noop),
      remove: apiFn('/api/security/shift/delete', 'POST', noop)
    },

    /** 巡逻人员排班（v8）：按日期×班次×巡逻区域指派保安 */
    patrolShift: {
      list: apiGet('/api/security/patrol-shift/list', noop),
      save: apiFn('/api/security/patrol-shift/save', 'POST', noop),
      remove: apiFn('/api/security/patrol-shift/delete', 'POST', noop)
    },

    point: {
      list: apiGet('/api/security/point/list', noop),
      save: apiFn('/api/security/point/save', 'POST', noop),
      remove: apiFn('/api/security/point/delete', 'POST', noop)
    },

    patrol: {
      list: apiGet('/api/security/patrol/list', noop),
      my: apiGet('/api/security/patrol/my', noop),
      save: apiFn('/api/security/patrol/save', 'POST', noop)
    },

    visitor: {
      list: apiGet('/api/security/visitor/list', noop),
      save: apiFn('/api/security/visitor/save', 'POST', noop),
      leave: apiFn('/api/security/visitor/leave', 'POST', noop),
      refuse: apiFn('/api/security/visitor/refuse', 'POST', noop),
      remove: apiFn('/api/security/visitor/delete', 'POST', noop)
    },

    event: {
      list: apiGet('/api/security/event/list', noop),
      save: apiFn('/api/security/event/save', 'POST', noop),
      handle: apiFn('/api/security/event/handle', 'POST', noop),
      remove: apiFn('/api/security/event/delete', 'POST', noop)
    }
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  window.HL.api.security = SECURITY
})(window)

;
/* ---------- assets/js/api/vehicle.js ---------- */
/*!
 * 车辆出入 API：车位、车辆档案、出入记录、放行、统计
 * 真实后端接口：/api/vehicle/*；Mock 处理器按约定占位（USE_MOCK=false）。
 */
(function (window) {
  'use strict'
  var apiGet = window.HL.apiGet
  var apiFn = window.HL.apiFn
  var noop = function () { return null }

  var VEHICLE = {
    space: {
      list: apiGet('/api/vehicle/space/list', noop),
      save: apiFn('/api/vehicle/space/save', 'POST', noop),
      remove: apiFn('/api/vehicle/space/delete', 'POST', noop)
    },

    /** 车辆档案（logistics/sysadmin/security） */
    list: apiGet('/api/vehicle/vehicle/list', noop),
    save: apiFn('/api/vehicle/vehicle/save', 'POST', noop),
    remove: apiFn('/api/vehicle/vehicle/delete', 'POST', noop),
    /** 业主：我的车辆 */
    mine: apiGet('/api/vehicle/mine', noop),

    access: {
      list: apiGet('/api/vehicle/access/list', noop),
      add: apiFn('/api/vehicle/access/add', 'POST', noop)
    },

    /** 车辆放行核心逻辑 */
    release: apiFn('/api/vehicle/release', 'POST', noop),

    /** 统计：spaceTotal/spaceBound/spaceFree/vehicleTotal/expiring/expired/blacklist/accessToday/feeToday */
    stats: apiGet('/api/vehicle/stats', noop),

    /** 门岗车牌提示（非黑名单车辆简表） */
    gateOptions: apiGet('/api/vehicle/gate/options', noop),

    /** 车辆档案业主下拉（辅助接口） */
    owners: apiGet('/api/vehicle/owners', noop)
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  window.HL.api.vehicle = VEHICLE
})(window)

;
/* ---------- assets/js/api/greening.js ---------- */
/*!
 * 绿化养护 API：window.HL.api.greening
 * - 总览：overview
 * - 绿化区域台账：areaList / areaSave / areaDelete
 * - 养护任务：taskList / taskSave / taskStart / taskDelete
 * - 养护记录：recordList / recordSave
 * - 养护台与员工下拉：my / staffList
 * 真实后端（USE_MOCK=false）；所有接口失败时 reject BizError，由页面 catch 后 toast。
 */
(function (window) {
  'use strict'
  const { apiGet, apiFn } = window.HL
  const idBody = (data) => (data !== null && typeof data === 'object') ? data : { id: data }

  const areaDeleteFn = apiFn('/api/greening/area/delete', 'POST', () => null)
  const taskDeleteFn = apiFn('/api/greening/task/delete', 'POST', () => null)
  const taskStartFn = apiFn('/api/greening/task/start', 'POST', () => null)
  const recordListFn = apiGet('/api/greening/record/list', () => null)

  const GREENING = {
    /** 养护统计：{areaCount, areaTotal, taskTotal, taskPending, taskDoing, taskDone, recordCount, todayTasks, overdueTasks} */
    overview: apiGet('/api/greening/overview', () => null),

    /** 绿化区域列表：{keyword} */
    areaList: apiGet('/api/greening/area/list', () => null),
    /** 新增/编辑绿化区域：{id?, name, location, areaSqm, plantType, managerName, status} */
    areaSave: apiFn('/api/greening/area/save', 'POST', () => null),
    /** 删除绿化区域：{id}（也兼容直接传数字） */
    areaDelete: function (data) { return areaDeleteFn(idBody(data)) },

    /** 养护任务列表：{status?, date?, keyword?}，行内含 overdue / overdueDays / today */
    taskList: apiGet('/api/greening/task/list', () => null),
    /** 新增/编辑养护任务：{id?, title, areaId, areaName, type, planDate, assigneeId, assigneeName, status, cycle, remark} */
    taskSave: apiFn('/api/greening/task/save', 'POST', () => null),
    /** 开始执行：{id}，状态 0 → 1 */
    taskStart: function (data) { return taskStartFn(idBody(data)) },
    /** 删除养护任务：{id} */
    taskDelete: function (data) { return taskDeleteFn(idBody(data)) },

    /** 养护记录列表：{taskId?, limit?}，默认 30 条倒序，photos 为字符串数组 */
    recordList: function (data) {
      if (data === undefined || data === null) return recordListFn({})
      if (typeof data === 'number') return recordListFn({ taskId: data })
      return recordListFn(data)
    },
    /** 完成打卡：{taskId, result:'完成'|'异常', remark, photos:[url]}，返回 {message, id} */
    recordSave: apiFn('/api/greening/record/save', 'POST', () => null),

    /** 我的养护台：{tasks, records, todayCount, pendingCount, doingCount, doneCount} */
    my: apiGet('/api/greening/my', () => null),

    /** 指派人下拉：{post:'greening'} */
    staffList: apiGet('/api/greening/staff/list', () => null)
  }

  /* 兼容分组式调用：HL.api.greening.task.list(...) 等 */
  GREENING.area = { list: GREENING.areaList, save: GREENING.areaSave, remove: GREENING.areaDelete }
  GREENING.task = { list: GREENING.taskList, save: GREENING.taskSave, start: GREENING.taskStart, remove: GREENING.taskDelete }
  GREENING.record = { list: GREENING.recordList, save: GREENING.recordSave }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  window.HL.api.greening = GREENING
})(window)

;
/* ---------- assets/js/api/owner-archive.js ---------- */
/*!
 * 业主档案 API：window.HL.api.ownerArchive（同时挂 owner_archive 别名）
 * - 列表/详情：list / detail / logList
 * - 业主维护：save
 * - 家庭成员：memberSave / memberDelete
 * - 宠物：petSave / petDelete
 * - 业主本人：me / updateMe
 * 真实后端（USE_MOCK=false）；失败 reject BizError，由页面 catch 后 toast。
 */
(function (window) {
  'use strict'
  const { apiGet, apiFn } = window.HL
  const obj = (data) => (data !== null && typeof data === 'object') ? data : {}

  const detailFn = apiGet('/api/owner-archive/detail', () => null)
  const logListFn = apiGet('/api/owner-archive/log/list', () => null)
  const memberDeleteFn = apiFn('/api/owner-archive/member/delete', 'POST', () => null)
  const petDeleteFn = apiFn('/api/owner-archive/pet/delete', 'POST', () => null)

  const OWNER_ARCHIVE = {
    /** 业主列表：{keyword?, building?, status?}，每行含 memberCount / petCount / vehicleCount / tenantCount */
    list: apiGet('/api/owner-archive/list', () => null),

    /** 业主档案详情：{id}（也兼容直接传数字）；返回 {owner, members, pets, changeLogs, vehicles, repairCount, lastRepairAt} */
    detail: function (data) {
      return detailFn(typeof data === 'number' ? { id: data } : obj(data))
    },

    /** 新增/编辑业主：{id?, name, building, room, phone, area, houseType, idCard, moveInDate, status, emergencyContact} */
    save: apiFn('/api/owner-archive/save', 'POST', () => null),

    /** 新增/编辑家庭成员：{id?, ownerId, name, relation, phone, idLast4, moveInDate, isTenant} */
    memberSave: apiFn('/api/owner-archive/member/save', 'POST', () => null),
    /** 删除家庭成员：{id} */
    memberDelete: function (data) { return memberDeleteFn(typeof data === 'number' ? { id: data } : obj(data)) },

    /** 新增/编辑宠物：{id?, ownerId, petType, name, breed, vaccineDate, licenseNo} */
    petSave: apiFn('/api/owner-archive/pet/save', 'POST', () => null),
    /** 删除宠物：{id} */
    petDelete: function (data) { return petDeleteFn(typeof data === 'number' ? { id: data } : obj(data)) },

    /** 变更记录：{ownerId}（也兼容直接传数字） */
    logList: function (data) {
      return logListFn(typeof data === 'number' ? { ownerId: data } : obj(data))
    },

    /** 业主本人档案：{owner, members, pets, vehicles, changeLogs} */
    me: apiGet('/api/owner-archive/me', () => null),

    /** 业主本人更新联系方式：{phone, emergencyContact}，返回更新后的 me */
    updateMe: apiFn('/api/owner-archive/updateMe', 'POST', () => null)
  }

  /* 兼容分组式调用：HL.api.ownerArchive.member.save(...) 等 */
  OWNER_ARCHIVE.member = { save: OWNER_ARCHIVE.memberSave, remove: OWNER_ARCHIVE.memberDelete }
  OWNER_ARCHIVE.pet = { save: OWNER_ARCHIVE.petSave, remove: OWNER_ARCHIVE.petDelete }
  OWNER_ARCHIVE.log = { list: OWNER_ARCHIVE.logList }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  window.HL.api.ownerArchive = OWNER_ARCHIVE
  window.HL.api.owner_archive = OWNER_ARCHIVE
})(window)

;
/* ---------- assets/js/api/staff.js ---------- */
/*!
 * 工作人员档案 API：/api/staff/*（v5）
 * 覆盖维修人员 / 保安 / 绿化养护员 / 设备管理员；含证书、排班与档案统计。
 */
(function (window) {
  'use strict'
  const { apiGet, apiFn } = window.HL

  const STAFF = {
    /** 档案列表（post: worker/security/greening/equipment；不传为全部） */
    list: apiGet('/api/staff/list', () => []),

    /** 档案详情 {type, id} */
    detail: apiGet('/api/staff/detail', () => null),

    /** 当前登录人员本人档案 */
    me: apiGet('/api/staff/me', () => null),

    /** 档案总览统计 */
    overview: apiGet('/api/staff/overview', () => ({})),

    /** 即将到期 / 已过期证书（days 默认 30） */
    expiring: apiGet('/api/staff/certs/expiring', () => []),

    /** 新增证书 */
    saveCert: apiFn('/api/staff/cert/save', 'POST', () => ({ message: '证书已保存' })),

    /** 删除证书 */
    deleteCert: apiFn('/api/staff/cert/delete', 'POST', () => '证书已删除')
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { staff: STAFF })
})(window)

;
/* ---------- assets/js/api/community.js ---------- */
/*!
 * 小区总览 / 楼栋档案 API（v9）：window.HL.api.community
 * 真实后端接口：/api/community/*；Mock 处理器按约定占位（USE_MOCK=false）。
 */
(function (window) {
  'use strict'
  var apiGet = window.HL.apiGet
  var noop = function () { return null }

  var communityGet = apiGet('/api/community/overview', noop)
  var buildingsGet = apiGet('/api/community/buildings', noop)
  var zoneStatsGet = apiGet('/api/community/zoneStats', noop)
  var buildingGet = apiGet('/api/community/building', noop)

  var COMMUNITY = {
    /**
     * 小区总览聚合：楼栋/户数/面积/业主/成员/租户/车辆/人员 + 工单/评价/设备/巡检/消防/收费/装修/投票。
     * 比率字段为 0-100 整数；满意度保留 1 位小数；金额保留 2 位小数。
     */
    overview: communityGet,

    /**
     * 楼栋列表（按 code 数字序）：building 表字段 +
     * ownerCount / orderCount / ordersPending / equipmentCount / fireCount / elevatorCount。
     */
    buildings: buildingsGet,

    /**
     * 楼栋详情，参数可为编号或数字主键：
     *   community.building({ id: 'B1' }) 或 community.building('B1') 或 community.building(1)
     * 返回 { building, owners, orders(最近 10 条), equipment, fireCount, elevatorCount, inspectionPlanCount }。
     */
    building: function (idOrParams) {
      var params = idOrParams
      if (params === undefined || params === null) params = {}
      if (typeof params !== 'object') params = { id: params }
      return buildingGet(params)
    },

    /** 分区聚合（可选）：[{ zone, buildingCount, unitTotal, householdTotal, areaTotal, ownerCount, ... }] */
    zoneStats: zoneStatsGet
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  window.HL.api.community = COMMUNITY
})(window)

;
/* ---------- assets/js/api/billing.js ---------- */
/*!
 * 物业收费 API（v9）：window.HL.api.billing
 * 真实后端接口：/api/billing/*；Mock 处理器按约定占位（USE_MOCK=false）。
 * 权限：overview/owners/save/generate/remind 仅 logistics/sysadmin；
 *       list/standards/pay 可由 owner 调用（list 自动仅本人账单，pay 仅可缴本人账单）。
 */
(function (window) {
  'use strict'
  var apiGet = window.HL.apiGet
  var apiFn = window.HL.apiFn
  var noop = function () { return null }

  var BILLING = {
    /** 收费总览（admin）：应收/已收/欠费/逾期/收缴率/本期/账期/按费用类型汇总 */
    overview: apiGet('/api/billing/overview', noop),

    /** 账单分页列表（admin 全量；owner 仅本人）：status=0|1|overdue、feeType、period、building、keyword、page、pageSize */
    list: apiGet('/api/billing/list', noop),

    /** 启用的收费标准（owner / admin 均可读） */
    standards: apiGet('/api/billing/standards', noop),

    /** 业主下拉（admin）：[{id,name,building,room,area,phone}] */
    owners: apiGet('/api/billing/owners', noop),

    /** 新增单项账单（admin）：{ownerId,feeType,period,amount,dueDate,remark?} */
    save: apiFn('/api/billing/save', 'POST', noop),

    /** 批量生成物业费（admin）：{period,feeType?} → {created,skipped,period,feeType} */
    generate: apiFn('/api/billing/generate', 'POST', noop),

    /** 缴费/收款：{id,method?} → {message,bill} */
    pay: apiFn('/api/billing/pay', 'POST', noop),

    /** 批量催缴（admin）：{ids?:number[]} → {count,amount} */
    remind: apiFn('/api/billing/remind', 'POST', noop)
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  window.HL.api.billing = BILLING
})(window)

;
/* ---------- assets/js/api/renovation.js ---------- */
/*!
 * 装修备案 API（v9 小区综合治理）：window.HL.api.renovation
 *
 * - list({status?, building?, keyword?})                  GET   /api/renovation/list
 *     admin 返回全部（按当前小区范围）；owner 仅返回本人。数组，每项含 renovation 全字段
 *     + overdue（status=1 且 endDate 早于今天）+ statusLabel 可读状态，createdAt 倒序。
 * - overview()                                             GET   /api/renovation/overview（仅 admin）
 *     返回 {total, pending, doing, done, rejected, overdue}
 * - save({ownerId?, company, content, startDate, endDate, deposit?, phone?})
 *                                                          POST  /api/renovation/save
 *     owner 忽略 ownerId 取本人档案；admin 必传 ownerId。返回新备案记录。
 * - review({id, action: 'approve' | 'reject', note?})     POST  /api/renovation/review（仅 admin）
 *     仅待审核可操作；驳回时 note 必填。返回更新后的记录。
 * - finish({id, note?}) / finish(id, note?)                POST  /api/renovation/finish（仅 admin）
 *     施工中 → 已完工；返回更新后的记录。
 * - remove({id}) / renovation.delete({id})                 POST  /api/renovation/delete（仅 admin）
 *     返回 {message}
 * - approve(id, note?) / reject(id, note?)                  review 的便捷封装
 *
 * 真实后端（USE_MOCK=false）；失败 reject BizError，由页面 catch 后 toast。
 */
(function (window) {
  'use strict'
  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  const { apiGet, apiFn } = window.HL
  const obj = (data) => (data !== null && typeof data === 'object') ? data : {}
  const idObj = (data) => (typeof data === 'number' || typeof data === 'string') ? { id: Number(data) } : obj(data)

  const listFn = apiGet('/api/renovation/list', () => [])
  const overviewFn = apiGet('/api/renovation/overview', () => ({ total: 0, pending: 0, doing: 0, done: 0, rejected: 0, overdue: 0 }))
  const reviewFn = apiFn('/api/renovation/review', 'POST', () => ({}))
  const finishFn = apiFn('/api/renovation/finish', 'POST', () => ({}))
  const deleteFn = apiFn('/api/renovation/delete', 'POST', () => ({ message: '已删除装修备案' }))

  const RENOVATION = {
    /** 列表查询：{status?, building?, keyword?}；返回备案数组 */
    list: function (data) { return listFn(obj(data)) },

    /** 管理端统计：{total, pending, doing, done, rejected, overdue} */
    overview: function () { return overviewFn({}) },

    /** 提交装修备案（owner / admin）；返回新备案记录 */
    save: apiFn('/api/renovation/save', 'POST', () => ({})),

    /** 审核（admin）：{id, action:'approve'|'reject', note?}；返回更新后的记录 */
    review: apiFn('/api/renovation/review', 'POST', () => ({})),

    /** 完工验收（admin）：{id, note?}（也兼容 finish(id, note?)）；返回更新后的记录 */
    finish: function (data, note) {
      var payload = Object.assign({}, idObj(data))
      if (note !== undefined && payload.note === undefined) payload.note = note
      return finishFn(payload)
    },

    /** 删除（admin）：{id}（也兼容直接传 id）；返回 {message} */
    remove: function (data) { return deleteFn(idObj(data)) },

    /** 审核通过的便捷封装：approve(id, note?) */
    approve: function (id, note) {
      return reviewFn({ id: Number(id), action: 'approve', note: note || '' })
    },

    /** 审核驳回的便捷封装：reject(id, note) */
    reject: function (id, note) {
      return reviewFn({ id: Number(id), action: 'reject', note: note || '' })
    }
  }

  /* 兼容按接口名调用：HL.api.renovation.delete({id}) */
  RENOVATION.delete = RENOVATION.remove

  window.HL.api.renovation = RENOVATION
})(window)

;
/* ---------- assets/js/api/vote.js ---------- */
/*!
 * 业主议事投票 API（v9）：window.HL.api.vote
 * 真实后端接口：/api/vote/*；Mock 处理器按约定占位（USE_MOCK=false）。
 */
(function (window) {
  'use strict'
  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}

  var apiGet = window.HL.apiGet
  var apiFn = window.HL.apiFn
  var noop = function () { return null }

  /** GET /api/vote/list：owner/logistics/sysadmin；owner 返回 myOptionId/voted/canVote */
  var list = apiGet('/api/vote/list', noop)

  /** GET /api/vote/overview：logistics/sysadmin 统计 */
  var overview = apiGet('/api/vote/overview', noop)

  var castFn = apiFn('/api/vote/cast', 'POST', noop)
  var saveFn = apiFn('/api/vote/save', 'POST', noop)
  var closeFn = apiFn('/api/vote/close', 'POST', noop)
  var deleteFn = apiFn('/api/vote/delete', 'POST', noop)

  /** 结束/删除既支持对象 {id}，也兼容直接传数字 id */
  function withId(fn, data) {
    if (data !== null && typeof data === 'object') {
      return fn(data)
    }
    return fn({ id: data })
  }

  var VOTE = {
    list: list,
    overview: overview,

    /** 提交投票：{voteId, optionId} → 更新后的议题（含 message/optionId） */
    cast: function (data) { return castFn(data || {}) },

    /** 发起议题：{title, description?, startDate, endDate, options:[string,...]} → 新议题 */
    save: function (data) { return saveFn(data || {}) },

    /** 结束投票：{id} → 更新后的议题（含 message） */
    close: function (data) { return withId(closeFn, data) },

    /** 删除议题（级联删除选项与投票记录）：{id} → {message,id} */
    remove: function (data) { return withId(deleteFn, data) }
  }
  // `delete` 是保留字，用别名暴露，页面与调用方均可使用 vote.remove 或 vote.delete
  VOTE['delete'] = VOTE.remove

  window.HL.api.vote = VOTE
})(window)

;
/* ---------- assets/js/site-map.js ---------- */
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

;
/* ---------- assets/js/components/tags.js ---------- */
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
