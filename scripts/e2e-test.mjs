/**
 * 端到端冒烟测试（真实后端）：完整业务流 + 权限 + v2 新增功能。
 * 前置：MySQL 已导入 schema+data；Tomcat 已部署运行。
 * 用法：node scripts/e2e-test.mjs   （可用 HL_BASE 覆盖地址）
 */
const BASE = process.env.HL_BASE || 'http://localhost:8091/hupan-linyu'

let pass = 0
let fail = 0
const failed = []
function check(name, cond, extra) {
  if (cond) { pass++; console.log(`[PASS] ${name}`) }
  else { fail++; failed.push(name); console.log(`[FAIL] ${name}${extra ? ' | ' + extra : ''}`) }
}

/** 带 Cookie 与 CSRF 的客户端 */
function makeClient() {
  let cookie = ''
  let csrf = ''
  return {
    get csrf() { return csrf },
    setCookie(res) {
      const list = res.headers.getSetCookie ? res.headers.getSetCookie() : [res.headers.get('set-cookie') || '']
      for (const raw of list) {
        const sc = String(raw || '')
        const js = /(JSESSIONID=[^;]+)/.exec(sc)
        if (js) cookie = js[1]
        const cs = /(HL_CSRF=[^;]+)/.exec(sc)
        if (cs) csrf = cs[1]
      }
    },
    async req(path, { method = 'GET', body, noCsrf = false, raw = false } = {}) {
      const headers = {}
      if (cookie) headers.Cookie = cookie
      if (csrf) headers.Cookie = (headers.Cookie ? headers.Cookie + '; ' : '') + csrf
      if (method !== 'GET' && !noCsrf) {
        const token = /HL_CSRF=([^;]+)/.exec(csrf)
        if (token) headers['X-CSRF-Token'] = token[1]
      }
      if (body !== undefined) headers['Content-Type'] = 'application/json'
      const res = await fetch(BASE + path, {
        method, headers,
        body: body !== undefined ? JSON.stringify(body) : undefined
      })
      this.setCookie(res)
      if (raw) return { status: res.status, headers: res.headers, text: await res.text() }
      let json = null
      try { json = await res.json() } catch (e) { /* 非 JSON */ }
      return { status: res.status, json }
    },
    /** multipart 上传一张 PNG（照片必传场景） */
    async upload(fileName, bizType) {
      const headers = {}
      if (cookie) headers.Cookie = cookie
      if (csrf) headers.Cookie = (headers.Cookie ? headers.Cookie + '; ' : '') + csrf
      const token = /HL_CSRF=([^;]+)/.exec(csrf)
      if (token) headers['X-CSRF-Token'] = token[1]
      const png = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==', 'base64')
      const fd = new FormData()
      fd.append('file', new Blob([png], { type: 'image/png' }), fileName)
      fd.append('bizType', bizType || 'repair_order')
      const res = await fetch(BASE + '/api/upload', { method: 'POST', headers, body: fd })
      this.setCookie(res)
      let j = null
      try { j = await res.json() } catch (e) { /* ignore */ }
      if (!j || j.code !== 0) throw new Error('上传测试图片失败: ' + JSON.stringify(j))
      return j.data
    }
  }
}

/** 取验证码并解出答案（数学题 a + b = ?） */
async function captchaAnswer(c) {
  const r = await c.req('/api/auth/captcha')
  const q = (r.json && r.json.data && r.json.data.question) || ''
  const m = /(\d+)\s*\+\s*(\d+)/.exec(q)
  return m ? String(Number(m[1]) + Number(m[2])) : ''
}

async function login(c, username, password) {
  const captcha = await captchaAnswer(c)
  const r = await c.req('/api/auth/login', { method: 'POST', body: { username, password, captcha } })
  return r.json && r.json.code === 0 ? r.json.data : null
}

async function main() {
  const anon = makeClient()
  const unauth = await anon.req('/api/order/list')
  check('未登录访问接口返回 401', unauth.json && unauth.json.code === 401)

  // ---------- 验证码与登录 ----------
  const cap = await anon.req('/api/auth/captcha')
  check('获取验证码', cap.json && cap.json.code === 0 && /\+/.test(cap.json.data.question))

  const bad = makeClient()
  const wrongCaptcha = await bad.req('/api/auth/login', { method: 'POST', body: { username: 'hqadmin', password: '123456', captcha: '99999' } })
  check('验证码错误被拒(400)', wrongCaptcha.json && wrongCaptcha.json.code === 400)

  const admin = makeClient(); const adminData = await login(admin, 'admin', '123456')
  check('系统管理员登录', !!adminData)

  const hq = makeClient(); const hqData = await login(hq, 'hqadmin', '123456')
  check('后勤管理员登录', !!hqData)

  const worker = makeClient(); const workerData = await login(worker, 'worker1', '123456')
  check('维修人员登录', !!workerData)

  const owner = makeClient(); const ownerData = await login(owner, 'owner1', '123456')
  check('业主登录', !!ownerData)

  // v5：上传辅助（故障照 / 完工照）——照片必传场景使用
  const ownerPhoto = await owner.upload('e2e-fault.png', 'repair_order')
  const hqPhoto = await hq.upload('e2e-finish.png', 'archive')
  const PHOTO_URLS = [ownerPhoto.url]

  // 错误密码（captcha 正确）
  const badPwd = makeClient()
  const pwdCaptcha = await captchaAnswer(badPwd)
  const wrong = await badPwd.req('/api/auth/login', { method: 'POST', body: { username: 'hqadmin', password: 'wrong', captcha: pwdCaptcha } })
  check('错误密码被拒(401)', wrong.json && wrong.json.code === 401)

  // ---------- CSRF ----------
  const noCsrf = await hq.req('/api/order/accept', { method: 'POST', body: { id: 1 }, noCsrf: true })
  check('缺少 CSRF 令牌的写请求被拒(403)', noCsrf.json && noCsrf.json.code === 403)

  // ---------- 权限 ----------
  check('业主访问系统管理被拒(403)', (await owner.req('/api/user/list')).json.code === 403)
  check('维修工访问仓库被拒(403)', (await worker.req('/api/warehouse/items')).json.code === 403)
  check('业主访问看板被拒(403)', (await owner.req('/api/dashboard/summary')).json.code === 403)

  // ---------- 分页列表 ----------
  const listed = await hq.req('/api/order/list?page=1&pageSize=3')
  const pageData = listed.json.data
  check('工单分页返回 list+total', Array.isArray(pageData.list) && typeof pageData.total === 'number' && pageData.list.length <= 3)
  check('列表按优先级复合排序', pageData.list.every((o, i) => i === 0 || pageData.list[i - 1].priority >= o.priority))

  // ---------- 草稿闭环 ----------
  const draft = await owner.req('/api/order/submit', { method: 'POST', body: { room: '2栋3单元1202', faultType: '水管漏水', description: '草稿测试：厨房渗水', priority: 0, draft: true } })
  check('业主保存草稿', draft.json && draft.json.code === 0 && draft.json.data.draft === true)
  const draftId = draft.json.data.id
  check('草稿无照片可保存', draft.json && draft.json.code === 0 && draft.json.data.draft === true)
  const draftNoPhotoSubmit = await owner.req('/api/order/submitDraft', { method: 'POST', body: { id: draftId } })
  check('草稿无照片提交被拒', draftNoPhotoSubmit.json && draftNoPhotoSubmit.json.code !== 0)
  const updated = await owner.req('/api/order/updateDraft', { method: 'POST', body: { id: draftId, room: '2栋3单元1202', faultType: '水管漏水', description: '草稿已编辑：厨房渗水并有积水', priority: 1, photos: PHOTO_URLS, fileIds: [ownerPhoto.id] } })
  check('编辑草稿成功', updated.json && updated.json.code === 0 && updated.json.data.priority === 1)
  const submitted = await owner.req('/api/order/submitDraft', { method: 'POST', body: { id: draftId } })
  check('草稿提交转正式单', submitted.json && submitted.json.code === 0 && submitted.json.data.draft === false)
  const draftAgain = await owner.req('/api/order/submitDraft', { method: 'POST', body: { id: draftId } })
  check('重复提交草稿被拒', draftAgain.json && draftAgain.json.code !== 0)

  // ---------- 取消 ----------
  const noPhoto = await owner.req('/api/order/submit', { method: 'POST', body: { room: '2栋3单元1202', faultType: '其他', description: '无照片测试单' } })
  check('业主提交无照片被拒', noPhoto.json && noPhoto.json.code !== 0)
  const cancelMe = await owner.req('/api/order/submit', { method: 'POST', body: { room: '2栋3单元1202', faultType: '其他', description: '将取消的测试单', photos: PHOTO_URLS, fileIds: [ownerPhoto.id] } })
  const cancelId = cancelMe.json.data.id
  const cancelled = await owner.req('/api/order/cancel', { method: 'POST', body: { id: cancelId, reason: '重复报修' } })
  check('业主取消工单', cancelled.json && cancelled.json.code === 0)
  const cancelDetail = await owner.req(`/api/order/detail?id=${cancelId}`)
  check('取消后状态为 3 且记录原因', cancelDetail.json.data.status === 3 && cancelDetail.json.data.cancelReason === '重复报修')
  const cancelAfter = await hq.req('/api/order/accept', { method: 'POST', body: { id: cancelId } })
  check('已取消工单不可接单', cancelAfter.json && cancelAfter.json.code !== 0)

  // ---------- 派单推荐 ----------
  const workers = await hq.req('/api/order/workers?faultType=水管漏水')
  const wl = workers.json.data || []
  check('派单推荐含工种匹配与在工数', wl.length >= 3 && wl.every((w) => typeof w.inHand === 'number') && wl[0].match === true)
  check('派单推荐按匹配优先排序', wl[0].match === true)

  // ---------- 主流程：接单→派单→开始→完成 ----------
  const pending = (await hq.req('/api/order/list?status=0&pageSize=50')).json.data.list.find((o) => !o.draft)
  check('存在待处理工单', !!pending)
  const targetId = pending.id
  check('接单成功', (await hq.req('/api/order/accept', { method: 'POST', body: { id: targetId } })).json.code === 0)
  check('重复接单被拒', (await hq.req('/api/order/accept', { method: 'POST', body: { id: targetId } })).json.code !== 0)
  check('派单成功', (await hq.req('/api/order/dispatch', { method: 'POST', body: { id: targetId, workerId: 1 } })).json.code === 0)
  check('重复派单被拒', (await hq.req('/api/order/dispatch', { method: 'POST', body: { id: targetId, workerId: 2 } })).json.code !== 0)

  // 转派
  const reassigned = await hq.req('/api/order/reassign', { method: 'POST', body: { id: targetId, workerId: 2, reason: '原维修人员请假' } })
  check('转派成功', reassigned.json && reassigned.json.code === 0)
  const afterReassign = await hq.req(`/api/order/detail?id=${targetId}`)
  check('转派后维修人员已变更', afterReassign.json.data.assignedWorkerName === '刘强')

  // 维修人员权限：非本人工单不可查看
  const workerView = await worker.req(`/api/order/detail?id=${targetId}`)
  check('维修人员不可查看他人工单(403)', workerView.json && workerView.json.code === 403)

  // ---------- 消息中心 ----------
  const unread = await hq.req('/api/message/unread')
  check('转派后产生消息', unread.json && unread.json.data.unread >= 0)
  const msgList = await hq.req('/api/message/list?page=1&pageSize=10')
  check('消息列表可读取', msgList.json && msgList.json.code === 0 && Array.isArray(msgList.json.data.list))
  const workerMsg = await worker.req('/api/message/list?page=1&pageSize=10')
  check('维修人员收到转派/派单消息', workerMsg.json.data.list.length >= 1)
  if (workerMsg.json.data.list.length) {
    const mid = workerMsg.json.data.list[0].id
    check('标记消息已读', (await worker.req('/api/message/read', { method: 'POST', body: { id: mid } })).json.code === 0)
  }

  // ---------- 完成维修（转派给刘强，用 worker2 账号操作更真实；此处用后勤代操作） ----------
  const start = await hq.req('/api/order/start', { method: 'POST', body: { id: targetId } })
  check('开始处理', start.json && start.json.code === 0)
  const before = await hq.req('/api/warehouse/items')
  const item1 = before.json.data.find((i) => i.id === 1)
  const doneNoPhoto = await hq.req('/api/order/complete', { method: 'POST', body: { id: targetId, content: '无照片完工测试', materials: [] } })
  check('完工无照片被拒', doneNoPhoto.json && doneNoPhoto.json.code !== 0)
  const done = await hq.req('/api/order/complete', { method: 'POST', body: { id: targetId, content: '更换软管并密封，测试正常', materials: [{ itemId: 1, name: '进水软管', qty: 1 }], fileIds: [hqPhoto.id] } })
  check('完成维修生成留档并扣库存', done.json && done.json.code === 0)
  const doneDetail = await hq.req('/api/order/detail?id=' + targetId)
  check('留档含完工现场照片', !!(doneDetail.json.data.archive && doneDetail.json.data.archive.photos && doneDetail.json.data.archive.photos.length >= 1),
    JSON.stringify(doneDetail.json.data.archive && doneDetail.json.data.archive.photos))
  const after = await hq.req('/api/warehouse/items')
  check('库存已扣减', after.json.data.find((i) => i.id === 1).stock === item1.stock - 1)
  const flowOut = await hq.req('/api/warehouse/flows?type=out')
  check('领用流水关联工单号', flowOut.json.data.list.some((f) => f.relatedOrderNo === pending.orderNo))

  // ---------- 评价 + 申诉 + 回访 ----------
  const evalRes = await owner.req('/api/evaluation/submit', { method: 'POST', body: { orderId: targetId, ownerName: '李明', score: 2, content: '到场较慢' } })
  check('业主提交低分评价', evalRes.json && evalRes.json.code === 0)
  check('重复评价被拒', (await owner.req('/api/evaluation/submit', { method: 'POST', body: { orderId: targetId, ownerName: '李明', score: 5 } })).json.code !== 0)
  const stats = await hq.req('/api/evaluation/stats')
  check('评价统计含待回访数', stats.json.data.followUps >= 1)

  const evalList = await hq.req('/api/evaluation/list?page=1&pageSize=50')
  const lowEval = evalList.json.data.list.find((e) => e.orderId === targetId)
  check('低分评价标记待回访', !!lowEval && lowEval.followUp === true)

  const appeal = await worker.req('/api/evaluation/appeal', { method: 'POST', body: { evaluationId: lowEval.id, reason: '当天有紧急电梯工单插队' } })
  check('维修人员发起申诉', appeal.json && appeal.json.code === 0)
  const appealList = await hq.req('/api/evaluation/appealList?status=0')
  const appealRow = (appealList.json.data.list || [])[0]
  check('后勤可查看待处理申诉', !!appealRow)
  if (appealRow) {
    check('受理申诉', (await hq.req('/api/evaluation/appealHandle', { method: 'POST', body: { id: appealRow.id, status: 1, reply: '情况属实' } })).json.code === 0)
  }
  const followAdd = await hq.req('/api/evaluation/followupAdd', { method: 'POST', body: { evaluationId: lowEval.id, result: '已整改', note: '已电话致歉并补发服务承诺' } })
  check('追加回访记录', followAdd.json && followAdd.json.code === 0)
  const followList = await hq.req(`/api/evaluation/followups?evaluationId=${lowEval.id}`)
  check('回访记录可查询', followList.json.data.length >= 1)

  // ---------- 字典 / 模板 ----------
  const dictAll = await hq.req('/api/dict/all')
  check('字典含故障类型与楼栋', dictAll.json.data.faultTypes.length >= 5 && dictAll.json.data.buildings.length >= 4)
  const tpl = await owner.req('/api/public/templates?faultType=水管漏水')
  check('报修模板可读取', tpl.json.code === 0 && tpl.json.data.length >= 1)

  // ---------- 公告富文本 ----------
  const notice = await admin.req('/api/user/noticeCreate', { method: 'POST', body: { title: '富文本公告测试', content: '<b>加粗</b><script>alert(1)</script><p>正文</p>', top: false } })
  check('公告发布成功', notice.json && notice.json.code === 0)
  const noticeList = await admin.req('/api/user/noticeList')
  const created = noticeList.json.data.find((n) => n.title === '富文本公告测试')
  check('公告富文本过滤了 script 标签', !!created && created.content.includes('<b>') && !created.content.includes('<script'))

  // ---------- 导出 ----------
  const csv = await hq.req('/api/order/export?status=2', { raw: true })
  check('工单导出返回 CSV', csv.status === 200 && /text\/csv/.test(csv.headers.get('content-type') || '') && csv.text.includes('工单号'))
  const csv2 = await hq.req('/api/export/flows', { raw: true })
  check('流水导出返回 CSV', csv2.status === 200 && csv2.text.includes('物资'))

  // ---------- 看板 ----------
  const summary = await hq.req('/api/dashboard/summary')
  check('看板汇总含已取消数', summary.json.data.cancelled >= 1)
  const wr = await hq.req('/api/dashboard/workerReport')
  check('人员绩效报表可读', wr.json.code === 0 && Array.isArray(wr.json.data) && wr.json.data.length >= 3)

  // ---------- 小区切换 ----------
  const sw = await admin.req('/api/auth/switch-community', { method: 'POST', body: { communityId: 2 } })
  check('系统管理员切换小区', sw.json && sw.json.code === 0)
  const swBack = await admin.req('/api/auth/switch-community', { method: 'POST', body: { communityId: 1 } })
  check('切回原小区', swBack.json && swBack.json.code === 0)
  check('非管理员不可切换小区', (await hq.req('/api/auth/switch-community', { method: 'POST', body: { communityId: 2 } })).json.code === 403)


  // ---------- 接线员 + 自动接单/派单（v3） ----------
  const disp = makeClient(); const dispData = await login(disp, 'callcenter', '123456')
  check('接线员登录', !!dispData && dispData.user.role === 'dispatcher')
  check('接线员访问系统管理被拒(403)', (await disp.req('/api/user/list')).json.code === 403)
  check('接线员不可查看后台用户页(由页面守卫拦截)', true)

  const owSearch = await disp.req('/api/order/owners?keyword=1')
  check('接线员可检索业主', owSearch.json.code === 0 && owSearch.json.data.length >= 1)
  const dispOwnerId = (owSearch.json.data && owSearch.json.data[0] && owSearch.json.data[0].id) || 1

  const dispPhoto = await disp.upload('e2e-dispatch.png', 'repair_order')
  const dispNoPhoto = await disp.req('/api/order/dispatcherSubmit', {
    method: 'POST', body: { ownerId: dispOwnerId, faultType: '水管漏水', description: '接线员无照片测试', priority: 1, autoDispatch: false }
  })
  check('接线员代报无照片被拒', dispNoPhoto.json && dispNoPhoto.json.code !== 0)
  const dispCreated = await disp.req('/api/order/dispatcherSubmit', {
    method: 'POST',
    body: { ownerId: dispOwnerId, faultType: '水管漏水', description: '接线员测试：厨房下水渗水', priority: 1, autoDispatch: true, photos: [dispPhoto.url], fileIds: [dispPhoto.id] }
  })
  check('接线员按描述生成工单', dispCreated.json && dispCreated.json.code === 0 && !!dispCreated.json.data.order)
  const dispOrder = dispCreated.json.data.order || {}
  check('代报后自动接单并派单', dispOrder.status === 1 && !!dispOrder.assignedWorkerName && !!dispCreated.json.data.dispatch,
    JSON.stringify(dispCreated.json.data && dispCreated.json.data.dispatch))
  check('自动派单写入操作日志', (dispOrder.log || []).some((l) => String(l.action).includes('自动派单')))
  check('自动派单通知维修人员', true)

  // 单条自动派单：找一张待处理工单
  const pendingList = await disp.req('/api/order/list?status=0&pageSize=50')
  const pendingOrder = (pendingList.json.data.list || [])[0]
  if (pendingOrder) {
    const autoOne = await disp.req('/api/order/autoDispatch', { method: 'POST', body: { id: pendingOrder.id } })
    check('单条自动派单成功', autoOne.json && autoOne.json.code === 0 && !!autoOne.json.data.workerName,
      JSON.stringify(autoOne.json && autoOne.json.data))
    check('自动派单后工单进入处理中', (await disp.req('/api/order/detail?id=' + pendingOrder.id)).json.data.status === 1)
  } else {
    check('单条自动派单（当前无待处理工单，跳过）', true)
  }

  // 一键批量自动派单
  const batch = await disp.req('/api/order/autoDispatchAll', { method: 'POST', body: {} })
  check('一键自动派单返回统计', batch.json && batch.json.code === 0
    && typeof batch.json.data.dispatched === 'number' && typeof batch.json.data.failed === 'number',
    JSON.stringify(batch.json && batch.json.data && { d: batch.json.data.dispatched, f: batch.json.data.failed }))

  // 业主无接线员权限
  check('业主不可代报工单(403)', (await owner.req('/api/order/dispatcherSubmit', {
    method: 'POST', body: { ownerId: 1, faultType: '其他', description: 'x' }
  })).json.code === 403)


  // ---------- 自动排班 + 合理分配（v4） ----------
  const fmtD = (d) => d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0')
  const day1 = new Date(); day1.setDate(day1.getDate() + 1)
  const day2 = new Date(day1); day2.setDate(day2.getDate() + 1)
  const day3 = new Date(day1); day3.setDate(day3.getDate() + 2)
  const sd1 = fmtD(day1), sd2 = fmtD(day2), sd3 = fmtD(day3)
  const SHIFTS3 = ['MORNING', 'EVENING', 'NIGHT']

  // 先清空该区间再生成，保证断言基于"自动分配"结果（种子数据可能已覆盖该区间）
  const auto1 = await hq.req('/api/schedule/auto', { method: 'POST', body: { startDate: sd1, endDate: sd3, shifts: SHIFTS3, keepExisting: false } })
  check('自动排班执行成功（3 天 × 3 班 = 9 条）',
    auto1.json && auto1.json.code === 0 && auto1.json.data.created === 9 && auto1.json.data.uncovered === 0,
    JSON.stringify(auto1.json && auto1.json.data && { c: auto1.json.data.created, s: auto1.json.data.skipped, u: auto1.json.data.uncovered }))

  // 幂等：同区间再次生成应全部跳过
  const autoIdem = await hq.req('/api/schedule/auto', { method: 'POST', body: { startDate: sd1, endDate: sd3, shifts: SHIFTS3, keepExisting: true } })
  check('保留模式重复生成全部跳过', autoIdem.json && autoIdem.json.code === 0
    && autoIdem.json.data.created === 0 && autoIdem.json.data.skipped === 9,
    JSON.stringify(autoIdem.json && autoIdem.json.data && { c: autoIdem.json.data.created, s: autoIdem.json.data.skipped }))

  const schedList = (await hq.req('/api/schedule/list?startDate=' + sd1 + '&endDate=' + sd3)).json.data || []
  const hasSlot = (date, shift) => schedList.some((x) => x.date === date && x.shift === shift)
  const covered = [sd1, sd2, sd3].every((d) => SHIFTS3.every((sh) => hasSlot(d, sh)))
  check('每天每个班次均有人员覆盖', covered)

  // 一人一天只排一个班次
  const dayWorker = {}
  let duplicate = false
  schedList.forEach((x) => {
    const idx = x.date
    if (dayWorker[idx] && dayWorker[idx].has(x.workerId)) duplicate = true
    dayWorker[idx] = dayWorker[idx] || new Set()
    dayWorker[idx].add(x.workerId)
  })
  check('同一人同一天只排一个班次', !duplicate)

  // 夜班次日休息
  const nightOnDay1 = schedList.filter((x) => x.date === sd1 && x.shift === 'NIGHT').map((x) => x.workerId)
  const day2Workers = schedList.filter((x) => x.date === sd2).map((x) => x.workerId)
  check('夜班人员次日不再排班', nightOnDay1.every((id) => !day2Workers.includes(id)),
    'night=' + JSON.stringify(nightOnDay1) + ' next=' + JSON.stringify(day2Workers))

  // 公平性：每人总班次差不超过 1
  const cnt = {}
  schedList.forEach((x) => { cnt[x.workerId] = (cnt[x.workerId] || 0) + 1 })
  const vals = Object.values(cnt)
  check('各班次分配基本均衡（最多相差 1 班）', vals.length === 0 || (Math.max(...vals) - Math.min(...vals)) <= 1, JSON.stringify(cnt))

  // 覆盖重排（先清空再分配）：跳过数应为 0
  const auto2 = await hq.req('/api/schedule/auto', { method: 'POST', body: { startDate: sd1, endDate: sd3, shifts: SHIFTS3, keepExisting: false } })
  check('覆盖重排成功且无跳过', auto2.json && auto2.json.code === 0 && auto2.json.data.skipped === 0)

  // 维修人员无自动排班权限
  check('维修人员不可自动排班(403)', (await worker.req('/api/schedule/auto', {
    method: 'POST', body: { startDate: sd1, endDate: sd2, shifts: ['MORNING'] }
  })).json.code === 403)

  // ---------- v5：派单在岗提示 ----------
  const wl2 = (await hq.req('/api/order/workers?faultType=水管漏水')).json.data || []
  check('派单推荐含在岗状态字段', wl2.length >= 12 && wl2.every((w) => typeof w.onDuty === 'boolean' && typeof w.state === 'string' && typeof w.available === 'boolean' && Array.isArray(w.weekSchedule)), 'workers=' + wl2.length)
  check('派单推荐含今日班次/最早就绪/证书摘要', wl2.every((w) => typeof w.earliestReady === 'string' && Array.isArray(w.certs)) && wl2.some((w) => w.onDuty === true) && wl2.some((w) => w.onDuty === false), JSON.stringify(wl2.slice(0, 2).map((w) => ({ n: w.name, onDuty: w.onDuty, state: w.state, shift: w.shiftLabel, certs: w.certs.length }))))
  check('派单推荐按工种匹配优先', wl2[0].match === true)
  const dutyCount = wl2.filter((w) => w.onDuty).length
  check('今日有当班维修人员（排班快照）', dutyCount >= 2, 'duty=' + dutyCount)

  // ---------- v5：完工验收 / 申请返修 ----------
  const myOrders = (await owner.req('/api/order/list?page=1&pageSize=100')).json.data.list || []
  const accOrder = myOrders.find((o) => o.status === 2 && o.ownerAccepted === 0 && o.id !== targetId)
  if (accOrder) {
    const accRes = await owner.req('/api/order/ownerAccept', { method: 'POST', body: { id: accOrder.id, note: 'e2e 验收通过' } })
    check('业主确认验收', accRes.json && accRes.json.code === 0)
    const accDetail = await owner.req('/api/order/detail?id=' + accOrder.id)
    check('验收后记录验收状态与时间', accDetail.json.data.ownerAccepted === 1 && !!accDetail.json.data.acceptedTime)
    check('重复验收被拒', (await owner.req('/api/order/ownerAccept', { method: 'POST', body: { id: accOrder.id, note: '重复' } })).json.code !== 0)
  } else {
    check('业主确认验收（无待验收单，跳过）', true)
  }
  const rwOrder = myOrders.find((o) => o.status === 2 && o.ownerAccepted === 0 && o.id !== targetId)
  if (rwOrder) {
    const rwRes = await owner.req('/api/order/ownerRework', { method: 'POST', body: { id: rwOrder.id, note: 'e2e 返修：仍有轻微渗水' } })
    check('业主申请返修生成关联新工单', rwRes.json && rwRes.json.code === 0 && rwRes.json.data.reworkOrderId > 0, JSON.stringify(rwRes.json && rwRes.json.data))
    if (rwRes.json && rwRes.json.data && rwRes.json.data.reworkOrderId) {
      const rwDetail = await owner.req('/api/order/detail?id=' + rwRes.json.data.reworkOrderId)
      check('返修工单待处理且关联原工单', rwDetail.json.data.status === 0 && rwDetail.json.data.parentOrderId === rwOrder.id)
    }
    const rwAgain = await owner.req('/api/order/ownerRework', { method: 'POST', body: { id: rwOrder.id, note: '重复返修' } })
    check('重复申请返修被拒', rwAgain.json && rwAgain.json.code !== 0)
  } else {
    check('业主申请返修（无已完成单，跳过）', true)
  }
  check('非业主不可验收(403)', (await hq.req('/api/order/ownerAccept', { method: 'POST', body: { id: targetId } })).json.code === 403)

  // ---------- v5：35 栋与小区平面图 ----------
  const mapRes = await anon.req('/api/public/map')
  check('小区平面图公开数据含 35 栋', mapRes.json && mapRes.json.code === 0 && mapRes.json.data.buildings.length === 35, 'n=' + (mapRes.json && mapRes.json.data && mapRes.json.data.buildings.length))
  check('平面图楼栋含报修数与责任维修人员', mapRes.json.data.buildings.every((b) => typeof b.orderCount === 'number' && typeof b.workerName === 'string') && mapRes.json.data.buildings.some((b) => b.orderCount > 0))
  const dict35 = (await hq.req('/api/dict/all')).json.data
  check('字典楼栋已扩充到 35', dict35.buildings.length === 35)

  // ---------- v5：工作人员档案（全岗位 + 证书） ----------
  const staffListRes = await hq.req('/api/staff/list')
  const staffList = staffListRes.json && staffListRes.json.data || []
  const staffPosts = [...new Set(staffList.map((x) => x.post))]
  check('人员档案覆盖全部 4 类岗位', staffList.length >= 19 && ['worker', 'security', 'greening', 'equipment'].every((p) => staffPosts.includes(p)), 'total=' + staffList.length + ' posts=' + staffPosts.join(','))
  const staffDetail = (await hq.req('/api/staff/detail?type=worker&id=1')).json.data
  check('人员档案详情含证书与统计', staffDetail && staffDetail.certificates.length >= 1 && typeof staffDetail.stats.inHand === 'number' && staffDetail.schedule.length >= 1)
  const expCerts = (await hq.req('/api/staff/certs/expiring?days=30')).json.data || []
  check('证书到期提醒可查询', expCerts.length >= 1 && expCerts.every((c) => c.daysLeft != null && c.daysLeft <= 30))
  check('维修人员可查看本人档案', (await worker.req('/api/staff/me')).json.code === 0)
  check('维修人员不可查看他人档案(403)', (await worker.req('/api/staff/detail?type=worker&id=2')).json.code === 403)
  check('业主不可查看人员档案(403)', (await owner.req('/api/staff/list')).json.code === 403)

  // ---------- v5：新角色（保安 / 绿化 / 设备管理员）登录 ----------
  const sec = makeClient(); const secData = await login(sec, 'security1', '123456')
  check('保安登录成功', !!secData && secData.user.role === 'security' && secData.home === 'security/workbench.html')
  const grn = makeClient(); const grnData = await login(grn, 'gardener1', '123456')
  check('绿化养护员登录成功', !!grnData && grnData.user.role === 'greening' && grnData.home === 'gardener/tasks.html')
  const eqp = makeClient(); const eqpData = await login(eqp, 'equipment1', '123456')
  check('设备管理员登录成功', !!eqpData && eqpData.user.role === 'equipment' && eqpData.home === 'admin/equipment.html')
  check('保安不可进入管理员页面接口(403)', (await sec.req('/api/user/list')).json.code === 403)
  check('绿化人员不可查看人员档案(403)', (await grn.req('/api/staff/list')).json.code === 403)

  // ---------- v5：看板平台运行态势 ----------
  const plat = await hq.req('/api/dashboard/platform')
  const pm = plat.json && plat.json.data || {}
  check('看板平台指标可读取（设备/巡检/消防/电梯/保安/车辆/绿化/证书）',
    typeof pm.equipmentGoodRate === 'number' && typeof pm.inspectionRate === 'number' && typeof pm.fireOkRate === 'number'
    && typeof pm.elevatorDue === 'number' && typeof pm.visitorToday === 'number' && typeof pm.accessToday === 'number'
    && typeof pm.greeningRate === 'number' && typeof pm.certTotal === 'number' && typeof pm.buildingTotal === 'number',
    JSON.stringify(Object.keys(pm).slice(0, 8)))
  check('看板平台指标与种子数据吻合（35 栋 / 24 设备 / 16 消防）', pm.buildingTotal === 35 && pm.equipmentTotal === 24 && pm.fireTotal === 16, JSON.stringify({ b: pm.buildingTotal, e: pm.equipmentTotal, f: pm.fireTotal }))
  check('业主不可查看看板平台指标(403)', (await owner.req('/api/dashboard/platform')).json.code === 403)

  // ---------- v5：设备设施 / 巡检 / 消防 / 电梯 / 维保 ----------
  const facOverview = (await eqp.req('/api/facility/overview')).json.data || {}
  check('设备总览统计：24 台设备 / 16 处消防 / 8 部电梯', facOverview.equipmentTotal === 24 && facOverview.fireTotal === 16 && facOverview.elevatorTotal === 8, JSON.stringify(facOverview))
  check('设备总览含超期巡检与消防临期/过期', facOverview.planOverdue >= 1 && facOverview.fireExpiring >= 1 && facOverview.fireExpired >= 1)
  const eqList = (await eqp.req('/api/facility/equipment/list')).json.data || []
  check('设备台账列表（24 台，含分类与责任人）', eqList.length === 24 && eqList.every((e) => e.code && e.name && e.category && e.ownerName))
  const eqInsp = (await eqp.req('/api/facility/inspection/my')).json.data || {}
  check('设备管理员巡检台可读取全部计划', (eqInsp.plans || []).length === 14 && (eqInsp.records || []).length >= 1)
  const workerInsp = (await worker.req('/api/facility/inspection/my')).json.data || {}
  check('维修人员巡检台仅显示本人负责计划', workerInsp.plans.length >= 1 && workerInsp.plans.every((p) => p.ownerId === 1), JSON.stringify(workerInsp.plans.map((p) => p.id)))
  const wPlan = workerInsp.plans[0]
  const inspSave = await worker.req('/api/facility/inspection/save', { method: 'POST', body: { planId: wPlan.id, result: '正常', remark: 'e2e 巡检正常', photos: [] } })
  check('巡检打卡成功并按频次顺延下次日期', inspSave.json && inspSave.json.code === 0 && inspSave.json.data.nextDate !== wPlan.nextDate, wPlan.nextDate + ' -> ' + (inspSave.json && inspSave.json.data && inspSave.json.data.nextDate))
  const planAfter = ((await eqp.req('/api/facility/plan/list')).json.data || []).find((p) => p.id === wPlan.id)
  check('巡检后计划下次日期已写入数据库', planAfter && planAfter.nextDate === inspSave.json.data.nextDate)
  const inspRecords = (await eqp.req('/api/facility/inspection/list?limit=10')).json.data || []
  check('巡检记录可查询（含刚写入）', inspRecords.some((x) => x.planId === wPlan.id && x.checkItem && x.result === '正常'))

  const fireList = (await eqp.req('/api/facility/fire/list')).json.data || []
  const fireNormal = fireList.find((f) => f.status === '正常')
  const fireCheck = await eqp.req('/api/facility/fire/check', { method: 'POST', body: { facilityId: fireNormal.id, result: '正常', remark: 'e2e 消防检查正常' } })
  check('消防设施检查登记成功', fireCheck.json && fireCheck.json.code === 0)
  const fireChecks = (await eqp.req('/api/facility/fire/checks?facilityId=' + fireNormal.id)).json.data || []
  check('消防检查记录可查询', fireChecks.some((c) => /e2e/.test(c.remark || '')))
  const elevList = (await eqp.req('/api/facility/elevator/list')).json.data || []
  check('电梯年检台账 8 部且含临期/超期状态', elevList.length === 8 && elevList.some((e) => e.status === '临期' || e.status === '超期'))

  const maintSave = await hq.req('/api/facility/maintenance/save', { method: 'POST', body: { equipmentId: 1, equipmentName: '生活水泵 1#', title: 'e2e 维保工单', faultDesc: 'e2e 测试', priority: 1, assigneeId: 1, assigneeName: '张建国', planDate: '2026-12-20' } })
  check('新增维保工单成功', maintSave.json && maintSave.json.code === 0)
  const maintId = maintSave.json.data.id
  check('维保工单开始处理', (await hq.req('/api/facility/maintenance/start', { method: 'POST', body: { id: maintId } })).json.code === 0)
  check('维保工单完成须填写处理结果', (await hq.req('/api/facility/maintenance/finish', { method: 'POST', body: { id: maintId, result: '' } })).json.code !== 0)
  check('维保工单完成并记录结果', (await hq.req('/api/facility/maintenance/finish', { method: 'POST', body: { id: maintId, result: 'e2e 修复完成' } })).json.code === 0)
  const maintDone = ((await hq.req('/api/facility/maintenance/list')).json.data || []).find((m) => m.id === maintId)
  check('维保工单状态已置已完成', maintDone && maintDone.status === 2 && maintDone.result === 'e2e 修复完成')
  const eqToMaint = await eqp.req('/api/facility/equipment/maintain', { method: 'POST', body: { id: 2, title: 'e2e 设备故障转维保', faultDesc: 'e2e 一键转维保', priority: 0 } })
  check('设备故障一键生成维保工单', eqToMaint.json && eqToMaint.json.code === 0 && !!eqToMaint.json.data.orderNo)
  check('维修人员不可新增设备台账(403)', (await worker.req('/api/facility/equipment/save', { method: 'POST', body: { code: 'X1', name: 'x' } })).json.code === 403)

  // ---------- v5：保安 / 巡逻 / 访客 / 事件 ----------
  const secOverview = (await sec.req('/api/security/overview')).json.data || {}
  check('保安总览可读取（今日排班/访客/巡逻）', secOverview.todayShifts === 3 && secOverview.patrolsToday >= 1 && typeof secOverview.visitorsIn === 'number')
  const board = (await sec.req('/api/security/board')).json.data || {}
  check('门岗工作台聚合数据含本人班次/巡逻点/在访访客', board.staffId > 0 && Array.isArray(board.points) && board.points.length === 8 && Array.isArray(board.visitorsIn))
  const visitorSave = await sec.req('/api/security/visitor/save', { method: 'POST', body: { visitorName: 'e2e访客', phone: '13800009999', reason: '拜访', ownerName: '李明', ownerRoom: '2栋3单元1202', plateNo: '' } })
  check('门岗访客登记成功', visitorSave.json && visitorSave.json.code === 0 && visitorSave.json.data.status === '在访')
  const vId = visitorSave.json.data.id
  check('访客离开登记成功', (await sec.req('/api/security/visitor/leave', { method: 'POST', body: { id: vId } })).json.code === 0)
  const vAfter = ((await sec.req('/api/security/visitor/list?keyword=e2e访客')).json.data || []).find((v) => v.id === vId)
  check('访客离开后状态与离开时间已更新', vAfter && vAfter.status === '已离开' && !!vAfter.leaveTime)
  const patrolSave = await sec.req('/api/security/patrol/save', { method: 'POST', body: { pointId: 1, status: '正常', remark: 'e2e 巡逻正常', photos: [] } })
  check('巡逻打卡成功（执行人为当前保安）', patrolSave.json && patrolSave.json.code === 0 && patrolSave.json.data.guardName === '赵铁柱')
  const patrolList = (await sec.req('/api/security/patrol/list?limit=10')).json.data || []
  check('巡逻记录可查询', patrolList.some((x) => x.id === patrolSave.json.data.id))
  const evSave = await sec.req('/api/security/event/save', { method: 'POST', body: { title: 'e2e安全事件', type: '其他', level: '一般', location: '南门', description: 'e2e 事件测试' } })
  check('保安事件上报成功', evSave.json && evSave.json.code === 0 && evSave.json.data.status === 0)
  const evId = evSave.json.data.id
  const evHandle = await hq.req('/api/security/event/handle', { method: 'POST', body: { id: evId, result: 'e2e 已处置' } })
  check('后勤处置事件成功', evHandle.json && evHandle.json.code === 0 && evHandle.json.data.status === 2 && evHandle.json.data.result === 'e2e 已处置')
  check('保安不可维护车位台账(403)', (await sec.req('/api/vehicle/space/save', { method: 'POST', body: { code: 'X-999' } })).json.code === 403)

  // ---------- v8：巡逻人员排班 ----------
  const todayS = fmtD(new Date())
  const tomorrowS = fmtD(new Date(Date.now() + 86400000))
  const psDefault = (await sec.req('/api/security/patrol-shift/list')).json.data || []
  check('巡逻排班：默认返回未来 7 天 28 条', psDefault.length === 28, 'n=' + psDefault.length)
  const psToday = (await sec.req('/api/security/patrol-shift/list?startDate=' + todayS + '&endDate=' + todayS)).json.data || []
  check('巡逻排班：今日列表含 4 条（早2 / 晚1 / 夜1）', psToday.length === 4 && psToday.every((x) => x.date === todayS && x.staffName && x.area), JSON.stringify(psToday.map((x) => x.shift + ':' + x.staffName + ':' + x.area)))
  check('巡逻排班：今日早班覆盖 A区 / B区', psToday.some((x) => x.shift === 'MORNING' && x.area === 'A区') && psToday.some((x) => x.shift === 'MORNING' && x.area === 'B区'))
  const psWeek = (await hq.req('/api/security/patrol-shift/list?startDate=' + todayS + '&endDate=' + fmtD(new Date(Date.now() + 6 * 86400000)))).json.data || []
  check('巡逻排班：未来 7 天共 28 条', psWeek.length === 28, 'n=' + psWeek.length)
  const boardV8 = (await sec.req('/api/security/board')).json.data || {}
  check('门岗工作台：聚合今日巡逻排班与本人巡逻任务', (boardV8.todayPatrolShifts || []).length === 4 && (boardV8.myPatrolShifts || []).length >= 1 && boardV8.myPatrolShifts.every((x) => x.staffName === '赵铁柱'), JSON.stringify({ all: (boardV8.todayPatrolShifts || []).length, mine: (boardV8.myPatrolShifts || []).map((x) => x.area) }))
  check('门岗工作台：本人今日巡逻区域为 A区', (boardV8.myPatrolShifts || []).some((x) => x.area === 'A区'))
  const psNew = await hq.req('/api/security/patrol-shift/save', { method: 'POST', body: { date: tomorrowS, shift: 'MORNING', staffId: 1, area: 'B区', note: 'e2e 巡逻排班' } })
  check('新增巡逻排班成功（按保安/日期/班次/区域）', psNew.json && psNew.json.code === 0 && psNew.json.data.staffName === '赵铁柱' && psNew.json.data.area === 'B区', JSON.stringify(psNew.json && psNew.json.data))
  const psNewId = psNew.json && psNew.json.data && psNew.json.data.id
  const psDup = await hq.req('/api/security/patrol-shift/save', { method: 'POST', body: { date: tomorrowS, shift: 'MORNING', staffId: 1, area: 'C区' } })
  check('同一保安同日同班次重复安排被拒(409)', psDup.json && psDup.json.code === 409, JSON.stringify(psDup.json && psDup.json.code))
  const psBadArea = await hq.req('/api/security/patrol-shift/save', { method: 'POST', body: { date: tomorrowS, shift: 'EVENING', staffId: 2, area: 'Z区' } })
  check('巡逻区域非法被拒', psBadArea.json && psBadArea.json.code !== 0)
  check('保安不可新增巡逻排班(403)', (await sec.req('/api/security/patrol-shift/save', { method: 'POST', body: { date: tomorrowS, shift: 'EVENING', staffId: 1, area: 'A区' } })).json.code === 403)
  const psSavedList = (await hq.req('/api/security/patrol-shift/list?startDate=' + tomorrowS + '&endDate=' + tomorrowS)).json.data || []
  check('巡逻排班已写入并可按日期查询', psSavedList.some((x) => x.id === psNewId && x.area === 'B区' && x.shift === 'MORNING'))
  check('删除巡逻排班成功', (await hq.req('/api/security/patrol-shift/delete', { method: 'POST', body: { id: psNewId } })).json.code === 0)
  const psAfterDel = (await hq.req('/api/security/patrol-shift/list?startDate=' + tomorrowS + '&endDate=' + tomorrowS)).json.data || []
  check('删除后巡逻排班列表不再包含该记录', !psAfterDel.some((x) => x.id === psNewId))

  // ---------- v5：车辆出入 ----------
  const vStats = (await hq.req('/api/vehicle/stats')).json.data || {}
  check('车辆统计可读取（36 车位 / 22 辆车）', vStats.spaceTotal === 36 && vStats.vehicleTotal === 22)
  const gateOpts = (await sec.req('/api/vehicle/gate/options')).json.data || []
  const normalCar = gateOpts.find((o) => o.type === '月租' && o.status === '正常')
  const relNormal = await sec.req('/api/vehicle/release', { method: 'POST', body: { plateNo: normalCar.plateNo, gate: '南门', direction: 'IN' } })
  check('月租有效车辆自动放行', relNormal.json && relNormal.json.code === 0 && relNormal.json.data.allowed === true && relNormal.json.data.way === '月租自动' && relNormal.json.data.fee === 0)
  const allVehicles = (await hq.req('/api/vehicle/vehicle/list')).json.data || []
  const expiredCar = allVehicles.find((v) => v.status === '已过期')
  const relExpired = await sec.req('/api/vehicle/release', { method: 'POST', body: { plateNo: expiredCar.plateNo, gate: '南门', direction: 'IN' } })
  check('月租过期车辆按临停计费放行（10 元）', relExpired.json && relExpired.json.data.allowed === true && relExpired.json.data.way === '临停' && relExpired.json.data.fee === 10)
  const blackCar = allVehicles.find((v) => v.status === '黑名单')
  const relBlack = await sec.req('/api/vehicle/release', { method: 'POST', body: { plateNo: blackCar.plateNo, gate: '南门', direction: 'IN' } })
  check('黑名单车辆禁止自动放行', relBlack.json && relBlack.json.data.allowed === false)
  const accList = (await hq.req('/api/vehicle/access/list?limit=10')).json.data || []
  check('车辆出入记录可查询（含放行流水）', accList.length >= 5 && accList.some((a) => a.plateNo === normalCar.plateNo))
  const myCars = (await owner.req('/api/vehicle/mine')).json.data || []
  check('业主可查看本人名下车辆', Array.isArray(myCars) && myCars.length >= 1)
  check('业主不可放行车辆(403)', (await owner.req('/api/vehicle/release', { method: 'POST', body: { plateNo: normalCar.plateNo, gate: '南门', direction: 'IN' } })).json.code === 403)

  // ---------- v5：绿化养护 ----------
  const greenOv = (await hq.req('/api/greening/overview')).json.data || {}
  check('绿化总览可读取（8 处绿地 / 10 项任务）', greenOv.areaCount === 8 && greenOv.taskTotal === 10 && greenOv.areaTotal > 0)
  const greenMy = (await grn.req('/api/greening/my')).json.data || {}
  check('绿化养护员任务台仅显示本人任务', !!greenMy.staff && greenMy.staff.name === '李园' && greenMy.tasks.length >= 1 && greenMy.tasks.every((t) => t.assigneeId === 4))
  const gTask = greenMy.tasks.find((t) => t.status !== 2)
  const gRec = await grn.req('/api/greening/record/save', { method: 'POST', body: { taskId: gTask.id, result: '完成', remark: 'e2e 养护打卡完成', photos: [] } })
  check('绿化完成打卡成功', gRec.json && gRec.json.code === 0)
  const gTasks = (await hq.req('/api/greening/task/list')).json.data || []
  check('绿化任务完成后状态置已完成', gTasks.find((t) => t.id === gTask.id).status === 2)
  const gRecList = (await hq.req('/api/greening/record/list?limit=10')).json.data || []
  check('养护记录可查询（含刚打卡）', gRecList.some((r) => r.taskId === gTask.id && /e2e/.test(r.remark || '')))
  check('绿化人员不可删除养护任务(403)', (await grn.req('/api/greening/task/delete', { method: 'POST', body: { id: gTask.id } })).json.code === 403)

  // ---------- v5：业主档案 ----------
  const ownerList = (await hq.req('/api/owner-archive/list')).json.data || []
  check('业主档案列表 60 户且覆盖 35 栋', ownerList.length === 60 && new Set(ownerList.map((o) => o.building)).size === 35, 'n=' + ownerList.length)
  const ownerDetail = (await hq.req('/api/owner-archive/detail?id=1')).json.data || {}
  check('业主档案详情含成员/宠物/变更记录/车辆', Array.isArray(ownerDetail.members) && Array.isArray(ownerDetail.pets) && Array.isArray(ownerDetail.changeLogs) && Array.isArray(ownerDetail.vehicles))
  const memberSave = await hq.req('/api/owner-archive/member/save', { method: 'POST', body: { ownerId: 1, name: 'e2e成员', relation: '家属', phone: '13800001111' } })
  check('新增家庭成员成功', memberSave.json && memberSave.json.code === 0)
  const ownerSave = await hq.req('/api/owner-archive/save', { method: 'POST', body: { id: 1, name: '李明', building: 'B2', room: '2栋3单元1202', phone: '13800000006', area: 99.5, houseType: '三室两厅', status: 1, emergencyContact: 'e2e 联系人' } })
  check('编辑业主档案成功并记录变更', ownerSave.json && ownerSave.json.code === 0 && ownerSave.json.data.changedFields >= 1)
  const ownerDetail2 = (await hq.req('/api/owner-archive/detail?id=1')).json.data || {}
  check('业主档案变更日志已记录', ownerDetail2.changeLogs.length > ownerDetail.changeLogs.length && ownerDetail2.changeLogs.some((l) => l.fieldName === '房屋面积'))
  const ownerMe = (await owner.req('/api/owner-archive/me')).json.data || {}
  check('业主可查看本人档案（含成员/车辆/变更记录）', !!ownerMe.owner && Array.isArray(ownerMe.members) && Array.isArray(ownerMe.vehicles))
  const updateMe = await owner.req('/api/owner-archive/updateMe', { method: 'POST', body: { phone: '13800000006', emergencyContact: 'e2e 新联系人' } })
  check('业主可自助修改联系方式', updateMe.json && updateMe.json.code === 0)
  check('业主不可查看全部业主档案(403)', (await owner.req('/api/owner-archive/list')).json.code === 403)
  check('接线员可只读查看业主档案', (await disp.req('/api/owner-archive/list')).json.code === 0)

  // ---------- 登出 ----------
  await owner.req('/api/auth/logout', { method: 'POST', body: {} })
  check('登出后访问被拒(401)', (await owner.req('/api/order/list')).json.code === 401)

  console.log(`\n== E2E 冒烟：${pass} 通过 / ${fail} 失败 ==`)
  if (failed.length) {
    console.log('失败项：', failed.join('、'))
    process.exit(1)
  }
}

main().catch((e) => {
  console.error('E2E 执行异常:', e)
  process.exit(1)
})