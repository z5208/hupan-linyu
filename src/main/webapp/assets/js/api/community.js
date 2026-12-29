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
