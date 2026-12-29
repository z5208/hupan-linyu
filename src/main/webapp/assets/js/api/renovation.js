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
