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
