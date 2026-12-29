/*!
 * 字典与报修模板 API：
 * - /api/dict/{all|save|delete}：登录用户读取，系统管理员维护
 * - /api/public/{dict|templates}：公开读取（注册页/报修页）
 */
(function (window) {
  'use strict'
  const { apiGet, apiFn, apiFn: _apiFn } = window.HL

  const DICT_API = {
    /** 全量字典（故障类型 / 楼栋 / 明细） */
    all: apiGet('/api/dict/all', () => ({ faultTypes: window.HL.DICT.faultTypes, buildings: window.HL.DICT.buildings, items: [] })),

    /** 保存字典项（id 为空则新增） */
    save: apiFn('/api/dict/save', 'POST', (payload) => payload),

    /** 删除字典项 */
    remove: apiFn('/api/dict/delete', 'POST', (payload) => '已删除'),

    /** 公开：故障类型与楼栋（注册页、报修页） */
    publicAll: apiGet('/api/public/dict', () => ({ faultTypes: window.HL.DICT.faultTypes, buildings: window.HL.DICT.buildings })),

    /** 公开：报修模板（可按故障类型过滤） */
    templates: apiGet('/api/public/templates', () => [])
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { dict: DICT_API })
  void _apiFn
})(window)