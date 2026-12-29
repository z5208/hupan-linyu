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