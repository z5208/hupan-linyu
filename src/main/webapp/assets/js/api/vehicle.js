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
