/** v3 页面补丁：后勤工单页自动派单入口、业主报修可选自动派单。 */
import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const webapp = resolve(root, 'src', 'main', 'webapp')
const read = (f) => readFileSync(resolve(webapp, f), 'utf8')
const write = (f, s) => writeFileSync(resolve(webapp, f), s, 'utf8')
const log = []

// ---------- 1. 后勤工单页 ----------
{
  const f = 'admin/orders.html'
  let s = read(f)

  // 1.1 工具栏：一键自动派单
  if (!s.includes('btn-auto-all-orders')) {
    s = s.replace(
      '<button class="btn btn-sm btn-outline-success ms-auto" id="btn-export">',
      '<button class="btn btn-sm btn-warning" id="btn-auto-all-orders"><i class="bi bi-magic me-1"></i>一键自动派单</button>\n            <button class="btn btn-sm btn-outline-success ms-auto" id="btn-export">'
    )
    log.push('[OK] 工单页工具栏已加一键自动派单')
  }

  // 1.2 待处理行：自动派单按钮
  if (!s.includes('data-autodispatch')) {
    s = s.replace(
      `'<button class="btn btn-sm btn-outline-primary" data-accept="' + o.id + '">接单</button> ' +
                    '<button class="btn btn-sm btn-primary" data-dispatch="' + o.id + '">派单</button> ' +
                    '<button class="btn btn-sm btn-outline-danger" data-cancel="' + o.id + '">取消</button>'`,
      `'<button class="btn btn-sm btn-outline-primary" data-accept="' + o.id + '">接单</button> ' +
                    '<button class="btn btn-sm btn-primary" data-dispatch="' + o.id + '">派单</button> ' +
                    '<button class="btn btn-sm btn-warning" data-autodispatch="' + o.id + '">自动派单</button> ' +
                    '<button class="btn btn-sm btn-outline-danger" data-cancel="' + o.id + '">取消</button>'`
    )
    log.push('[OK] 待处理行已加自动派单按钮')
  }

  // 1.3 事件处理
  if (!s.includes('data-autodispatch\']')) {
    const anchor = `    /** 导出当前筛选条件 */`
    const code = `    /** 单条自动派单 */
    $(document).on('click', '[data-autodispatch]', function () {
      var id = Number($(this).data('autodispatch'))
      var btn = $(this).prop('disabled', true)
      window.HL.api.order.autoDispatch({ id: id }).then(function (r) {
        window.HL.toast('已自动派单给 ' + r.workerName + '（' + r.strategy + '）', 'success', 5000)
        renderList(); renderStats()
      }).catch(function (err) {
        window.HL.toast(err.message, 'danger')
        btn.prop('disabled', false)
      })
    })

    /** 一键自动派单全部待处理 */
    $('#btn-auto-all-orders').on('click', function () {
      if (!window.confirm('将按「工种匹配 → 当班优先 → 在工最少」为全部待处理工单自动接单并派单，确认继续？')) return
      var btn = $(this).prop('disabled', true).html('<span class="spinner-border spinner-border-sm me-1"></span>派单中…')
      window.HL.api.order.autoDispatchAll().then(function (r) {
        window.HL.toast('自动派单完成：成功 ' + r.dispatched + ' 单，失败 ' + r.failed + ' 单', r.failed ? 'warning' : 'success', 5000)
        renderList(); renderStats()
      }).catch(function (err) {
        window.HL.toast(err.message, 'danger')
      }).then(function () {
        btn.prop('disabled', false).html('<i class="bi bi-magic me-1"></i>一键自动派单')
      })
    })

    /** 导出当前筛选条件 */`
    s = s.replace(anchor, code)
    log.push('[OK] 工单页已加自动派单逻辑')
  }
  write(f, s)
}

// ---------- 2. 业主报修页：可选自动派单 ----------
{
  const f = 'owner/my-repairs.html'
  let s = read(f)

  if (!s.includes('id="r-auto"')) {
    s = s.replace(
      '<label class="form-label">紧急程度</label>',
      '<label class="form-label">紧急程度</label>'
    )
    // 在维修内容前插入选项：放在描述之后、照片之前（用照片标签做锚点）
    s = s.replace(
      '<label class="form-label">故障照片（支持多张，可选）</label>',
      `<div class="col-12">
              <div class="form-check form-switch">
                <input class="form-check-input" type="checkbox" id="r-auto">
                <label class="form-check-label" for="r-auto">提交后自动派单（系统按「工种匹配 → 当班优先 → 在工最少」自动接单并指派维修人员）</label>
              </div>
            </div>
            <label class="form-label">故障照片（支持多张，可选）</label>`
    )
    log.push('[OK] 业主报修弹窗已加自动派单开关')
  }

  if (!s.includes('autoDispatch: $(\'#r-auto\')')) {
    s = s.replace(
      `        priority: $('#r-priority').val(),`,
      `        priority: $('#r-priority').val(),
        autoDispatch: $('#r-auto').prop('checked'),`
    )
    s = s.replace(
      `      p.then(function (order) {
        window.HL.toast(draft ? '草稿已保存' : '报修提交成功，工单号：' + (order && order.orderNo ? order.orderNo : ''), 'success')`,
      `      p.then(function (order) {
        var msg = draft ? '草稿已保存' : '报修提交成功，工单号：' + (order && order.orderNo ? order.orderNo : '')
        if (order && order.dispatch) {
          msg += '，已自动派单给 ' + order.dispatch.workerName
        }
        window.HL.toast(msg, 'success')`
    )
    log.push('[OK] 业主提交已传自动派单参数')
  }
  write(f, s)
}

console.log(log.join('\n'))