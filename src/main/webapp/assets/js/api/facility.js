/*!
 * 设施设备模块 API：设备台账 / 巡检计划与记录 / 消防安全 / 电梯年检 / 维保工单
 * 所有接口均在 /api/facility/* 下；写操作使用 apiFn（POST JSON），查询使用 apiGet。
 * 同时提供分组调用（HL.api.facility.equipment.list）与扁平别名（HL.api.facility.equipmentList）。
 */
(function (window) {
  'use strict'

  const { apiGet, apiFn } = window.HL

  // ---------- 设备台账 ----------
  const EQUIPMENT = {
    list: apiGet('/api/facility/equipment/list', () => []),
    save: apiFn('/api/facility/equipment/save', 'POST', () => null),
    remove: apiFn('/api/facility/equipment/delete', 'POST', () => null),
    /** 由设备一键生成维保工单 */
    maintain: apiFn('/api/facility/equipment/maintain', 'POST', () => null)
  }

  // ---------- 巡检计划 ----------
  const PLAN = {
    list: apiGet('/api/facility/plan/list', () => []),
    save: apiFn('/api/facility/plan/save', 'POST', () => null),
    remove: apiFn('/api/facility/plan/delete', 'POST', () => null)
  }

  // ---------- 巡检记录 / 巡检台 ----------
  const INSPECTION = {
    list: apiGet('/api/facility/inspection/list', () => []),
    save: apiFn('/api/facility/inspection/save', 'POST', () => null),
    my: apiGet('/api/facility/inspection/my', () => ({ plans: [], records: [], todayCount: 0, overdueCount: 0, completedCount: 0 })),
    remind: apiFn('/api/facility/inspection/remind', 'POST', () => ({ count: 0 }))
  }

  // ---------- 消防安全 ----------
  const FIRE = {
    list: apiGet('/api/facility/fire/list', () => []),
    save: apiFn('/api/facility/fire/save', 'POST', () => null),
    remove: apiFn('/api/facility/fire/delete', 'POST', () => null),
    check: apiFn('/api/facility/fire/check', 'POST', () => null),
    checks: apiGet('/api/facility/fire/checks', () => [])
  }

  // ---------- 电梯年检 / 维保 ----------
  const ELEVATOR = {
    list: apiGet('/api/facility/elevator/list', () => []),
    save: apiFn('/api/facility/elevator/save', 'POST', () => null),
    remove: apiFn('/api/facility/elevator/delete', 'POST', () => null)
  }

  // ---------- 辅助：维修人员下拉（/api/worker/list 仅后勤/系统管理员可访问） ----------
  const WORKER = {
    list: apiGet('/api/facility/worker/list', () => [])
  }

  // ---------- 维保工单 ----------
  const MAINTENANCE = {
    list: apiGet('/api/facility/maintenance/list', () => []),
    save: apiFn('/api/facility/maintenance/save', 'POST', () => null),
    start: apiFn('/api/facility/maintenance/start', 'POST', () => null),
    finish: apiFn('/api/facility/maintenance/finish', 'POST', () => null),
    remove: apiFn('/api/facility/maintenance/delete', 'POST', () => null)
  }

  const FACILITY = {
    overview: apiGet('/api/facility/overview', () => ({})),

    equipment: EQUIPMENT,
    plan: PLAN,
    inspection: INSPECTION,
    fire: FIRE,
    elevator: ELEVATOR,
    maintenance: MAINTENANCE,
    worker: WORKER,

    // 扁平别名，便于页面或其他模块直接调用
    equipmentList: EQUIPMENT.list,
    equipmentSave: EQUIPMENT.save,
    equipmentDelete: EQUIPMENT.remove,
    equipmentMaintain: EQUIPMENT.maintain,
    planList: PLAN.list,
    planSave: PLAN.save,
    planDelete: PLAN.remove,
    inspectionList: INSPECTION.list,
    inspectionSave: INSPECTION.save,
    inspectionMy: INSPECTION.my,
    inspectionRemind: INSPECTION.remind,
    fireList: FIRE.list,
    fireSave: FIRE.save,
    fireDelete: FIRE.remove,
    fireCheck: FIRE.check,
    fireChecks: FIRE.checks,
    elevatorList: ELEVATOR.list,
    elevatorSave: ELEVATOR.save,
    elevatorDelete: ELEVATOR.remove,
    maintenanceList: MAINTENANCE.list,
    maintenanceSave: MAINTENANCE.save,
    maintenanceStart: MAINTENANCE.start,
    maintenanceFinish: MAINTENANCE.finish,
    maintenanceDelete: MAINTENANCE.remove,
    workerList: WORKER.list
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  window.HL.api.facility = FACILITY
})(window)
