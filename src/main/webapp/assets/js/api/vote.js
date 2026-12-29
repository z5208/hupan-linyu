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
