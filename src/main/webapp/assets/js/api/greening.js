/*!
 * 绿化养护 API：window.HL.api.greening
 * - 总览：overview
 * - 绿化区域台账：areaList / areaSave / areaDelete
 * - 养护任务：taskList / taskSave / taskStart / taskDelete
 * - 养护记录：recordList / recordSave
 * - 养护台与员工下拉：my / staffList
 * 真实后端（USE_MOCK=false）；所有接口失败时 reject BizError，由页面 catch 后 toast。
 */
(function (window) {
  'use strict'
  const { apiGet, apiFn } = window.HL
  const idBody = (data) => (data !== null && typeof data === 'object') ? data : { id: data }

  const areaDeleteFn = apiFn('/api/greening/area/delete', 'POST', () => null)
  const taskDeleteFn = apiFn('/api/greening/task/delete', 'POST', () => null)
  const taskStartFn = apiFn('/api/greening/task/start', 'POST', () => null)
  const recordListFn = apiGet('/api/greening/record/list', () => null)

  const GREENING = {
    /** 养护统计：{areaCount, areaTotal, taskTotal, taskPending, taskDoing, taskDone, recordCount, todayTasks, overdueTasks} */
    overview: apiGet('/api/greening/overview', () => null),

    /** 绿化区域列表：{keyword} */
    areaList: apiGet('/api/greening/area/list', () => null),
    /** 新增/编辑绿化区域：{id?, name, location, areaSqm, plantType, managerName, status} */
    areaSave: apiFn('/api/greening/area/save', 'POST', () => null),
    /** 删除绿化区域：{id}（也兼容直接传数字） */
    areaDelete: function (data) { return areaDeleteFn(idBody(data)) },

    /** 养护任务列表：{status?, date?, keyword?}，行内含 overdue / overdueDays / today */
    taskList: apiGet('/api/greening/task/list', () => null),
    /** 新增/编辑养护任务：{id?, title, areaId, areaName, type, planDate, assigneeId, assigneeName, status, cycle, remark} */
    taskSave: apiFn('/api/greening/task/save', 'POST', () => null),
    /** 开始执行：{id}，状态 0 → 1 */
    taskStart: function (data) { return taskStartFn(idBody(data)) },
    /** 删除养护任务：{id} */
    taskDelete: function (data) { return taskDeleteFn(idBody(data)) },

    /** 养护记录列表：{taskId?, limit?}，默认 30 条倒序，photos 为字符串数组 */
    recordList: function (data) {
      if (data === undefined || data === null) return recordListFn({})
      if (typeof data === 'number') return recordListFn({ taskId: data })
      return recordListFn(data)
    },
    /** 完成打卡：{taskId, result:'完成'|'异常', remark, photos:[url]}，返回 {message, id} */
    recordSave: apiFn('/api/greening/record/save', 'POST', () => null),

    /** 我的养护台：{tasks, records, todayCount, pendingCount, doingCount, doneCount} */
    my: apiGet('/api/greening/my', () => null),

    /** 指派人下拉：{post:'greening'} */
    staffList: apiGet('/api/greening/staff/list', () => null)
  }

  /* 兼容分组式调用：HL.api.greening.task.list(...) 等 */
  GREENING.area = { list: GREENING.areaList, save: GREENING.areaSave, remove: GREENING.areaDelete }
  GREENING.task = { list: GREENING.taskList, save: GREENING.taskSave, start: GREENING.taskStart, remove: GREENING.taskDelete }
  GREENING.record = { list: GREENING.recordList, save: GREENING.recordSave }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  window.HL.api.greening = GREENING
})(window)
