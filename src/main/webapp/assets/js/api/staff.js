/*!
 * 工作人员档案 API：/api/staff/*（v5）
 * 覆盖维修人员 / 保安 / 绿化养护员 / 设备管理员；含证书、排班与档案统计。
 */
(function (window) {
  'use strict'
  const { apiGet, apiFn } = window.HL

  const STAFF = {
    /** 档案列表（post: worker/security/greening/equipment；不传为全部） */
    list: apiGet('/api/staff/list', () => []),

    /** 档案详情 {type, id} */
    detail: apiGet('/api/staff/detail', () => null),

    /** 当前登录人员本人档案 */
    me: apiGet('/api/staff/me', () => null),

    /** 档案总览统计 */
    overview: apiGet('/api/staff/overview', () => ({})),

    /** 即将到期 / 已过期证书（days 默认 30） */
    expiring: apiGet('/api/staff/certs/expiring', () => []),

    /** 新增证书 */
    saveCert: apiFn('/api/staff/cert/save', 'POST', () => ({ message: '证书已保存' })),

    /** 删除证书 */
    deleteCert: apiFn('/api/staff/cert/delete', 'POST', () => '证书已删除')
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { staff: STAFF })
})(window)
