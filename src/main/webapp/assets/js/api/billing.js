/*!
 * 物业收费 API（v9）：window.HL.api.billing
 * 真实后端接口：/api/billing/*；Mock 处理器按约定占位（USE_MOCK=false）。
 * 权限：overview/owners/save/generate/remind 仅 logistics/sysadmin；
 *       list/standards/pay 可由 owner 调用（list 自动仅本人账单，pay 仅可缴本人账单）。
 */
(function (window) {
  'use strict'
  var apiGet = window.HL.apiGet
  var apiFn = window.HL.apiFn
  var noop = function () { return null }

  var BILLING = {
    /** 收费总览（admin）：应收/已收/欠费/逾期/收缴率/本期/账期/按费用类型汇总 */
    overview: apiGet('/api/billing/overview', noop),

    /** 账单分页列表（admin 全量；owner 仅本人）：status=0|1|overdue、feeType、period、building、keyword、page、pageSize */
    list: apiGet('/api/billing/list', noop),

    /** 启用的收费标准（owner / admin 均可读） */
    standards: apiGet('/api/billing/standards', noop),

    /** 业主下拉（admin）：[{id,name,building,room,area,phone}] */
    owners: apiGet('/api/billing/owners', noop),

    /** 新增单项账单（admin）：{ownerId,feeType,period,amount,dueDate,remark?} */
    save: apiFn('/api/billing/save', 'POST', noop),

    /** 批量生成物业费（admin）：{period,feeType?} → {created,skipped,period,feeType} */
    generate: apiFn('/api/billing/generate', 'POST', noop),

    /** 缴费/收款：{id,method?} → {message,bill} */
    pay: apiFn('/api/billing/pay', 'POST', noop),

    /** 批量催缴（admin）：{ids?:number[]} → {count,amount} */
    remind: apiFn('/api/billing/remind', 'POST', noop)
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  window.HL.api.billing = BILLING
})(window)
