/** v4 前端补丁：自动排班接口 + 排班页自动排班弹窗。 */
import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const webapp = resolve(root, 'src', 'main', 'webapp')
const read = (f) => readFileSync(resolve(webapp, f), 'utf8')
const write = (f, s) => writeFileSync(resolve(webapp, f), s, 'utf8')
const log = []

// ---------- 1. api/schedule.js ----------
{
  const f = 'assets/js/api/schedule.js'
  let s = read(f)
  if (!s.includes('autoArrange')) {
    s = s.replace(
      `    /** 维修人员：我的排班 */`,
      `    /** 自动排班（合理分配：每班有人 / 一人一天一班 / 夜班次日休息 / 公平轮换） */
    autoArrange: apiFn('/api/schedule/auto', 'POST', (payload) => ({
      created: 0, skipped: 0, uncovered: 0, days: 0, shifts: [], workers: [], preview: []
    })),

    /** 维修人员：我的排班 */`
    )
    write(f, s)
    log.push('[OK] api/schedule.js 已加 autoArrange')
  } else { log.push('[SKIP] api/schedule.js 已含 autoArrange') }
}

// ---------- 2. admin/schedule.html ----------
{
  const f = 'admin/schedule.html'
  let s = read(f)

  // 2.1 工具栏按钮
  if (!s.includes('btn-auto-schedule')) {
    s = s.replace(
      '<button class="btn btn-sm btn-primary ms-auto" data-bs-toggle="modal" data-bs-target="#addModal">',
      '<button class="btn btn-sm btn-success ms-auto" data-bs-toggle="modal" data-bs-target="#autoModal"><i class="bi bi-magic me-1"></i>自动排班</button>\n            <button class="btn btn-sm btn-primary" data-bs-toggle="modal" data-bs-target="#addModal">'
    )
    log.push('[OK] 排班页已加自动排班按钮')
  }

  // 2.2 弹窗
  if (!s.includes('id="autoModal"')) {
    const modal = `
  <!-- 自动排班 Modal -->
  <div class="modal fade" id="autoModal" tabindex="-1">
    <div class="modal-dialog modal-lg">
      <div class="modal-content">
        <div class="modal-header">
          <h6 class="modal-title"><i class="bi bi-magic me-1"></i>自动排班（合理分配）</h6>
          <button class="btn-close" data-bs-dismiss="modal"></button>
        </div>
        <div class="modal-body">
          <div class="row g-3">
            <div class="col-md-4">
              <label class="form-label">开始日期</label>
              <input type="date" class="form-control" id="au-start">
            </div>
            <div class="col-md-4">
              <label class="form-label">结束日期</label>
              <input type="date" class="form-control" id="au-end">
            </div>
            <div class="col-md-4">
              <label class="form-label">参与班次</label>
              <div class="d-flex gap-2 flex-wrap">
                <div class="form-check"><input class="form-check-input" type="checkbox" id="au-m" checked><label class="form-check-label" for="au-m">早班</label></div>
                <div class="form-check"><input class="form-check-input" type="checkbox" id="au-e" checked><label class="form-check-label" for="au-e">晚班</label></div>
                <div class="form-check"><input class="form-check-input" type="checkbox" id="au-n" checked><label class="form-check-label" for="au-n">夜班</label></div>
              </div>
            </div>
            <div class="col-12">
              <div class="form-check form-switch">
                <input class="form-check-input" type="checkbox" id="au-keep" checked>
                <label class="form-check-label" for="au-keep">
                  保留已有排班（只补空缺）
                  <span class="text-secondary small">关闭则先清空该日期范围再重新分配</span>
                </label>
              </div>
            </div>
            <div class="col-12">
              <div class="alert alert-light border small mb-0">
                <b>分配规则：</b>每天每个班次至少 1 人 · 同一人一天只排 1 个班次 · <b>夜班次日休息</b>（不接早班）·
                公平轮换（优先安排总班次最少、同班次次数最少的人）。
              </div>
            </div>
          </div>
          <div id="au-result" class="mt-3"></div>
        </div>
        <div class="modal-footer">
          <button class="btn btn-outline-secondary" data-bs-dismiss="modal">关闭</button>
          <button class="btn btn-primary" id="au-run"><i class="bi bi-play-fill me-1"></i>开始自动排班</button>
        </div>
      </div>
    </div>
  </div>

  <script src="../assets/vendor/jquery/jquery.min.js"></script>`
    s = s.replace('  <script src="../assets/vendor/jquery/jquery.min.js"></script>', modal)
    log.push('[OK] 排班页已加自动排班弹窗')
  }

  // 2.3 脚本：默认日期 + 调用 + 结果渲染
  if (!s.includes('au-run')) {
    const anchor = "    renderWeek()"
    const code = `    // ---------- 自动排班 ----------
    function dstr2(d) {
      return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0')
    }
    function initAutoDates() {
      var t = new Date()
      var e = new Date()
      e.setDate(e.getDate() + 6)
      $('#au-start').val(dstr2(t))
      $('#au-end').val(dstr2(e))
    }
    $('[data-bs-target="#autoModal"]').on('click', function () {
      if (!$('#au-start').val()) initAutoDates()
      $('#au-result').html('')
    })
    $('#au-run').on('click', function () {
      var shifts = []
      if ($('#au-m').prop('checked')) shifts.push('MORNING')
      if ($('#au-e').prop('checked')) shifts.push('EVENING')
      if ($('#au-n').prop('checked')) shifts.push('NIGHT')
      var start = $('#au-start').val()
      var end = $('#au-end').val()
      if (!start || !end) { window.HL.toast('请选择日期范围', 'warning'); return }
      if (!shifts.length) { window.HL.toast('请至少选择一个班次', 'warning'); return }
      if (!$('#au-keep').prop('checked')) {
        if (!window.confirm('将清空 ' + start + ' ~ ' + end + ' 的已有排班并重新分配，确认继续？')) return
      }
      var btn = $(this).prop('disabled', true).html('<span class="spinner-border spinner-border-sm me-1"></span>排班中…')
      window.HL.api.schedule.autoArrange({
        startDate: start, endDate: end, shifts: shifts, keepExisting: $('#au-keep').prop('checked')
      }).then(function (r) {
        renderAutoResult(r)
        window.HL.toast('自动排班完成：新增 ' + r.created + ' 条，跳过 ' + r.skipped
          + ' 条，未覆盖 ' + r.uncovered + ' 班次', r.uncovered ? 'warning' : 'success', 5000)
        renderWeek(); renderDetail()
      }).catch(function (err) {
        window.HL.toast(err.message, 'danger')
      }).then(function () {
        btn.prop('disabled', false).html('<i class="bi bi-play-fill me-1"></i>开始自动排班')
      })
    })

    function renderAutoResult(r) {
      var badge = { new: 'bg-success', skip: 'bg-secondary', uncovered: 'bg-danger' }
      var label = { new: '新增', skip: '保留', uncovered: '未覆盖' }
      var workers = (r.workers || []).map(function (w) {
        return '<span class="badge bg-light text-dark border me-1 mb-1">' + window.HL.escapeHtml(w.name) + '：' + w.count + ' 班</span>'
      }).join('')
      var rows = (r.preview || []).map(function (p) {
        return '<tr class="' + (p.status === 'uncovered' ? 'urgent-row' : '') + '">' +
          '<td class="small">' + window.HL.escapeHtml(p.date) + '</td>' +
          '<td>' + window.HL.escapeHtml(p.shiftLabel) + '</td>' +
          '<td>' + (window.HL.escapeHtml(p.workerName) || '-') + '</td>' +
          '<td><span class="badge ' + (badge[p.status] || 'bg-secondary') + '">' + (label[p.status] || p.status) + '</span></td>' +
          '<td class="small text-secondary">' + window.HL.escapeHtml(p.reason || '') + '</td></tr>'
      }).join('')
      $('#au-result').html(
        '<div class="d-flex flex-wrap gap-3 mb-2 small">' +
        '<span class="badge bg-success">新增 ' + r.created + '</span>' +
        '<span class="badge bg-secondary">跳过 ' + r.skipped + '</span>' +
        '<span class="badge bg-danger">未覆盖 ' + r.uncovered + '</span>' +
        '<span class="badge bg-primary">共 ' + r.days + ' 天</span></div>' +
        '<div class="mb-2 small text-secondary">各维修人员班次数（越均匀越合理）：</div>' +
        '<div class="mb-2">' + workers + '</div>' +
        '<div style="max-height:300px;overflow:auto"><table class="table table-sm table-hover align-middle"><thead><tr>' +
        '<th>日期</th><th>班次</th><th>维修人员</th><th>状态</th><th>说明</th></tr></thead><tbody>' +
        rows + '</tbody></table></div>'
      )
    }
    initAutoDates()

    renderWeek()`
    if (s.includes(anchor)) {
      s = s.replace(anchor, code)
      log.push('[OK] 排班页已加自动排班脚本')
    } else {
      log.push('[SKIP] 未找到 renderWeek 锚点')
    }
  }
  write(f, s)
}

console.log(log.join('\n'))