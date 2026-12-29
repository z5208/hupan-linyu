/**
 * 页面功能补丁脚本（v2）：为各页面追加新功能的最小侵入式改造。
 * 特点：优先使用"追加独立 <script> 块"的方式，避免改动原有作用域代码。
 * 用法：node scripts/patch-pages-v2.mjs
 */
import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const webapp = resolve(root, 'src', 'main', 'webapp')
const log = []
function read(p) { return readFileSync(resolve(webapp, p), 'utf8') }
function write(p, s) { writeFileSync(resolve(webapp, p), s, 'utf8') }
function patch(file, label, fn) {
  let s = read(file)
  const before = s
  s = fn(s)
  if (s === before) { log.push(`[SKIP] ${file} :: ${label}`); return }
  write(file, s)
  log.push(`[OK]   ${file} :: ${label}`)
}
/** 在 </body> 前追加一个独立脚本块 */
function appendScript(html, code) {
  return html.replace('</body>', `<script>\n  $(function () {\n${code}\n  })\n  </script>\n</body>`)
}
/** 在 </body> 前追加一段 HTML（卡片/按钮） */
function appendHtml(html, block) {
  return html.replace('</body>', `${block}\n</body>`)
}

// ============================================================
// 1. 维修端：完成维修附件 + 低分申诉
// ============================================================
patch('worker/tasks.html', '附件/申诉', (s) => {
  if (!s.includes('finishFiles')) {
    s = s.replace(
      "$('#fm-confirm').on('click', function () {",
      `// 完成维修附件上传（随留档归档）
    var finishFiles = []
    $('#finish-photos').on('change', function () {
      var files = Array.prototype.slice.call(this.files)
      this.value = ''
      files.forEach(function (file) {
        window.HL.api.upload.upload(file, 'archive').then(function (res) {
          finishFiles.push(res)
          $('#finish-photo-preview').append('<span class="badge bg-secondary"><i class="bi bi-paperclip me-1"></i>' + window.HL.escapeHtml(res.fileName) + '</span>')
        }).catch(function (err) { window.HL.toast(err.message, 'danger') })
      })
    })

    $('#fm-confirm').on('click', function () {`)
  }
  s = s.replace(
    "content: content, materials: materials",
    "content: content, materials: materials, fileIds: finishFiles.map(function (f) { return f.id })"
  )
  s = s.replace(
    "$('#fm-content').val('')",
    "$('#fm-content').val(''); finishFiles = []; $('#finish-photo-preview').html('')"
  )
  // 详情内低分申诉按钮
  s = s.replace(
    "html += '<div class=\"fw-bold mb-2 mt-3\">留档</div>",
    "html += (o.evaluation && o.evaluation.score <= 2 ? '<button class=\"btn btn-sm btn-outline-danger mb-2\" data-appeal=\"' + o.evaluation.id + '\">对低分评价发起申诉</button>' : '') + '<div class=\"fw-bold mb-2 mt-3\">留档</div>"
  )
  return appendScript(s, `
    $(document).on('click', '[data-appeal]', function () {
      var eid = Number($(this).data('appeal'))
      var reason = window.prompt('请输入申诉理由（如：到场提前、故障非维修范围等）')
      if (reason === null) return
      if (!reason.trim()) { window.HL.toast('请填写申诉理由', 'warning'); return }
      window.HL.api.evaluation.appeal({ evaluationId: eid, reason: reason.trim() }).then(function (msg) {
        window.HL.toast(msg || '申诉已提交', 'success')
      }).catch(function (err) { window.HL.toast(err.message, 'danger') })
    })`)
})

// ============================================================
// 2. 业主评价：导出 + 申诉处理卡片
// ============================================================
patch('admin/evaluations.html', '导出/申诉', (s) => {
  s = s.replace(
    '<input type="text" class="form-control form-control-sm" style="width:220px" id="f-keyword" placeholder="搜索业主/内容/工单号">',
    '<input type="text" class="form-control form-control-sm" style="width:220px" id="f-keyword" placeholder="搜索业主/内容/工单号">\n            <button class="btn btn-sm btn-outline-success" id="btn-eval-export"><i class="bi bi-file-earmark-excel me-1"></i>导出 CSV</button>'
  )
  s = appendHtml(s, `
<!-- 评价申诉处理 -->
<div class="hl-card">
  <div class="hl-card-title"><i class="bi bi-exclamation-diamond text-danger"></i>评价申诉处理</div>
  <div class="d-flex justify-content-between align-items-center mb-2">
    <span class="small text-secondary">维修人员对低分评价可发起申诉，后勤在此受理或驳回。</span>
    <button class="btn btn-sm btn-outline-secondary" id="btn-appeal-refresh"><i class="bi bi-arrow-repeat me-1"></i>刷新</button>
  </div>
  <div id="appeal-list"><div class="text-secondary small">加载中…</div></div>
</div>`)
  return appendScript(s, `
    // 导出当前筛选
    $('#btn-eval-export').on('click', function () {
      window.open(window.HL.exportUrl('/api/evaluation/export', {
        minScore: $('#f-min').val(), keyword: $('#f-keyword').val().trim()
      }), '_blank')
    })

    // 申诉列表与处理
    function renderAppeals() {
      window.HL.api.evaluation.appealList({ status: -1, page: 1, pageSize: 50 }).then(function (res) {
        var rows = (res && res.list) || []
        if (!rows.length) { $('#appeal-list').html('<div class="text-secondary small">暂无申诉</div>'); return }
        var statusText = { 0: '<span class="badge bg-warning text-dark">待处理</span>', 1: '<span class="badge bg-success">已受理</span>', 2: '<span class="badge bg-secondary">已驳回</span>' }
        $('#appeal-list').html('<div class="table-responsive"><table class="table table-sm table-hover align-middle"><thead><tr>' +
          '<th>评价ID</th><th>申诉人</th><th>理由</th><th>时间</th><th>状态</th><th class="text-end">操作</th></tr></thead><tbody>' +
          rows.map(function (a) {
            return '<tr><td>' + a.evaluationId + '</td><td>' + window.HL.escapeHtml(a.applicantName || '') + '</td>' +
              '<td class="small">' + window.HL.escapeHtml(a.reason || '') + '</td>' +
              '<td class="small text-secondary">' + window.HL.fmt.datetime(a.createdAt) + '</td>' +
              '<td>' + (statusText[a.status] || a.status) + '</td>' +
              '<td class="text-end">' + (a.status === 0
                ? '<button class="btn btn-sm btn-success" data-appeal-accept="' + a.id + '">受理</button> ' +
                  '<button class="btn btn-sm btn-outline-secondary" data-appeal-reject="' + a.id + '">驳回</button>'
                : '<span class="small text-secondary">' + window.HL.escapeHtml(a.reply || '') + '</span>') + '</td></tr>'
          }).join('') + '</tbody></table></div>')
      }).catch(function (err) { $('#appeal-list').html('<div class="text-danger small">' + err.message + '</div>') })
    }
    function handleAppeal(id, status) {
      var reply = window.prompt(status === 1 ? '受理说明（可留空）' : '驳回理由') || ''
      window.HL.api.evaluation.appealHandle({ id: id, status: status, reply: reply }).then(function (msg) {
        window.HL.toast(msg || '已处理', 'success'); renderAppeals()
      }).catch(function (err) { window.HL.toast(err.message, 'danger') })
    }
    $(document).on('click', '[data-appeal-accept]', function () { handleAppeal(Number($(this).data('appeal-accept')), 1) })
    $(document).on('click', '[data-appeal-reject]', function () { handleAppeal(Number($(this).data('appeal-reject')), 2) })
    $('#btn-appeal-refresh').on('click', renderAppeals)
    renderAppeals()`)
})

// ============================================================
// 3. 系统管理：字典维护 + 公告富文本工具条
// ============================================================
patch('admin/users.html', '字典/富文本', (s) => {
  s = appendHtml(s, `
<!-- 数据字典维护 -->
<div class="hl-card">
  <div class="hl-card-title"><i class="bi bi-book text-primary"></i>数据字典维护（故障类型 / 楼栋）</div>
  <div class="hl-toolbar">
    <select class="form-select form-select-sm" style="width:140px" id="dict-type">
      <option value="fault_type">故障类型</option>
      <option value="building">楼栋</option>
    </select>
    <input class="form-control form-control-sm" style="width:130px" id="dict-key" placeholder="键（如 water）">
    <input class="form-control form-control-sm" style="width:150px" id="dict-value" placeholder="显示值（如 水管漏水）">
    <button class="btn btn-sm btn-primary" id="dict-add"><i class="bi bi-plus-lg me-1"></i>新增</button>
  </div>
  <div id="dict-list"></div>
</div>`)
  return appendScript(s, `
    function renderDict() {
      window.HL.api.dict.all().then(function (d) {
        var items = (d && d.items) || []
        var type = $('#dict-type').val()
        var rows = items.filter(function (i) { return i.dictType === type })
        if (!rows.length) { $('#dict-list').html('<div class="text-secondary small">暂无字典项</div>'); return }
        $('#dict-list').html('<div class="table-responsive"><table class="table table-sm table-hover align-middle"><thead><tr>' +
          '<th>键</th><th>显示值</th><th>排序</th><th>状态</th><th class="text-end">操作</th></tr></thead><tbody>' +
          rows.map(function (i) {
            return '<tr><td class="small">' + window.HL.escapeHtml(i.dictKey) + '</td>' +
              '<td>' + window.HL.escapeHtml(i.dictValue) + '</td>' +
              '<td>' + (i.sortNo || 0) + '</td>' +
              '<td>' + (i.enabled ? '<span class="badge bg-success">启用</span>' : '<span class="badge bg-secondary">停用</span>') + '</td>' +
              '<td class="text-end"><button class="btn btn-sm btn-outline-danger" data-dict-del="' + i.id + '">删除</button></td></tr>'
          }).join('') + '</tbody></table></div>')
      }).catch(function (err) { $('#dict-list').html('<div class="text-danger small">' + err.message + '</div>') })
    }
    $('#dict-type').on('change', renderDict)
    $('#dict-add').on('click', function () {
      var payload = { dictType: $('#dict-type').val(), dictKey: $('#dict-key').val().trim(),
        dictValue: $('#dict-value').val().trim(), sortNo: 99 }
      if (!payload.dictKey || !payload.dictValue) { window.HL.toast('请填写键与显示值', 'warning'); return }
      window.HL.api.dict.save(payload).then(function () {
        window.HL.toast('字典项已新增', 'success')
        $('#dict-key').val(''); $('#dict-value').val('')
        renderDict()
      }).catch(function (err) { window.HL.toast(err.message, 'danger') })
    })
    $(document).on('click', '[data-dict-del]', function () {
      if (!window.confirm('确认删除该字典项？')) return
      window.HL.api.dict.remove({ id: Number($(this).data('dict-del')) }).then(function () {
        window.HL.toast('已删除', 'success'); renderDict()
      }).catch(function (err) { window.HL.toast(err.message, 'danger') })
    })
    renderDict()

    // 公告富文本工具条：对 textarea 选区加粗/斜体/列表
    var toolbar = '<div class="btn-group btn-group-sm mb-1" id="nt-toolbar">' +
      '<button type="button" class="btn btn-outline-secondary" data-wrap="b"><b>B</b></button>' +
      '<button type="button" class="btn btn-outline-secondary" data-wrap="i"><i>I</i></button>' +
      '<button type="button" class="btn btn-outline-secondary" data-wrap="u"><u>U</u></button>' +
      '<button type="button" class="btn btn-outline-secondary" data-wrap="ul">列表</button>' +
      '</div>'
    $('#nt-content').before(toolbar)
    $('#nt-toolbar button').on('click', function () {
      var tag = $(this).data('wrap')
      var el = document.getElementById('nt-content')
      if (!el) return
      var start = el.selectionStart, end = el.selectionEnd
      var val = el.value
      var sel = val.substring(start, end) || '文本'
      var wrapped = tag === 'ul' ? '<ul><li>' + sel + '</li></ul>' : '<' + tag + '>' + sel + '</' + tag + '>'
      el.value = val.substring(0, start) + wrapped + val.substring(end)
      el.focus()
      el.selectionStart = el.selectionEnd = start + wrapped.length
    })`)
})

// ============================================================
// 4. 看板：维修人员绩效
// ============================================================
patch('admin/dashboard.html', '人员绩效', (s) => {
  s = appendHtml(s, `
<!-- 维修人员绩效 -->
<div class="hl-card">
  <div class="hl-card-title"><i class="bi bi-person-gear text-primary"></i>维修人员绩效（完成量 / 平均工时 / 及时率 / 评分 / 回访）</div>
  <div id="worker-report"><div class="text-secondary small">加载中…</div></div>
</div>`)
  return appendScript(s, `
    window.HL.api.dashboard.workerReport().then(function (rows) {
      rows = rows || []
      if (!rows.length) { $('#worker-report').html('<div class="text-secondary small">暂无数据</div>'); return }
      $('#worker-report').html('<div class="table-responsive"><table class="table table-hover align-middle"><thead><tr>' +
        '<th>维修人员</th><th>工种</th><th>完成量</th><th>平均工时(h)</th><th>及时率</th><th>平均评分</th><th>回访次数</th></tr></thead><tbody>' +
        rows.map(function (w) {
          return '<tr><td class="fw-bold">' + window.HL.escapeHtml(w.name) + '<div class="small text-secondary">' + window.HL.escapeHtml(w.skillLevel || '') + '</div></td>' +
            '<td>' + window.HL.escapeHtml(w.trade || '') + '</td>' +
            '<td>' + w.doneCount + '</td>' +
            '<td>' + (w.avgHours || 0) + '</td>' +
            '<td>' + (w.doneCount ? w.onTimeRate + '%' : '-') + '</td>' +
            '<td>' + (w.avgScore ? window.HL.C.stars(Math.round(w.avgScore)) + ' ' + w.avgScore : '-') + '</td>' +
            '<td>' + (w.followUps || 0) + '</td></tr>'
        }).join('') + '</tbody></table></div>')
    }).catch(function (err) { $('#worker-report').html('<div class="text-danger small">' + err.message + '</div>') })`)
})

// ============================================================
// 5. 留档 / 库存：导出按钮
// ============================================================
patch('admin/archive.html', '导出', (s) => {
  s = s.replace(
    '<button class="btn btn-sm btn-primary" id="btn-search"><i class="bi bi-search me-1"></i>检索</button>',
    '<button class="btn btn-sm btn-primary" id="btn-search"><i class="bi bi-search me-1"></i>检索</button>\n            <button class="btn btn-sm btn-outline-success" id="btn-archive-export"><i class="bi bi-file-earmark-excel me-1"></i>导出 CSV</button>'
  )
  return appendScript(s, `
    $('#btn-archive-export').on('click', function () {
      window.open(window.HL.exportUrl('/api/export/archives', {
        building: $('#f-building').val(), startDate: $('#f-start').val(),
        endDate: $('#f-end').val(), keyword: $('#f-keyword').val().trim()
      }), '_blank')
    })`)
})

patch('admin/inventory.html', '导出', (s) => {
  s = s.replace(
    '<span class="small text-secondary ms-auto" id="flow-count"></span>',
    '<button class="btn btn-sm btn-outline-success ms-auto" id="btn-flow-export"><i class="bi bi-file-earmark-excel me-1"></i>导出流水</button>\n            <span class="small text-secondary ms-2" id="flow-count"></span>'
  )
  return appendScript(s, `
    $('#btn-flow-export').on('click', function () {
      window.open(window.HL.exportUrl('/api/export/flows', { type: $('#f-flow-type').val() }), '_blank')
    })`)
})

// ============================================================
// 6. 首页：公告富文本渲染
// ============================================================
patch('index.html', '富文本公告', (s) => {
  return s.replace(
    "esc(n.content)",
    "n.content"
  )
})

// ============================================================
// 7. 注册页：楼栋来自字典接口
// ============================================================
patch('register.html', '楼栋字典', (s) => {
  return appendScript(s, `
    window.HL.api.dict.publicAll().then(function (d) {
      var list = (d && d.buildings) || []
      if (list.length) {
        $('#building').html(list.map(function (b) {
          return '<option value="' + b.id + '">' + window.HL.escapeHtml(b.name) + '</option>'
        }).join(''))
      }
    }).catch(function () {})`)
})

console.log(log.join('\n'))
console.log(`\n完成：${log.filter((l) => l.startsWith('[OK]')).length} 项已修改，${log.filter((l) => l.startsWith('[SKIP]')).length} 项跳过`)