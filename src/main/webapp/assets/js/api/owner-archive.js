/*!
 * 业主档案 API：window.HL.api.ownerArchive（同时挂 owner_archive 别名）
 * - 列表/详情：list / detail / logList
 * - 业主维护：save
 * - 家庭成员：memberSave / memberDelete
 * - 宠物：petSave / petDelete
 * - 业主本人：me / updateMe
 * 真实后端（USE_MOCK=false）；失败 reject BizError，由页面 catch 后 toast。
 */
(function (window) {
  'use strict'
  const { apiGet, apiFn } = window.HL
  const obj = (data) => (data !== null && typeof data === 'object') ? data : {}

  const detailFn = apiGet('/api/owner-archive/detail', () => null)
  const logListFn = apiGet('/api/owner-archive/log/list', () => null)
  const memberDeleteFn = apiFn('/api/owner-archive/member/delete', 'POST', () => null)
  const petDeleteFn = apiFn('/api/owner-archive/pet/delete', 'POST', () => null)

  const OWNER_ARCHIVE = {
    /** 业主列表：{keyword?, building?, status?}，每行含 memberCount / petCount / vehicleCount / tenantCount */
    list: apiGet('/api/owner-archive/list', () => null),

    /** 业主档案详情：{id}（也兼容直接传数字）；返回 {owner, members, pets, changeLogs, vehicles, repairCount, lastRepairAt} */
    detail: function (data) {
      return detailFn(typeof data === 'number' ? { id: data } : obj(data))
    },

    /** 新增/编辑业主：{id?, name, building, room, phone, area, houseType, idCard, moveInDate, status, emergencyContact} */
    save: apiFn('/api/owner-archive/save', 'POST', () => null),

    /** 新增/编辑家庭成员：{id?, ownerId, name, relation, phone, idLast4, moveInDate, isTenant} */
    memberSave: apiFn('/api/owner-archive/member/save', 'POST', () => null),
    /** 删除家庭成员：{id} */
    memberDelete: function (data) { return memberDeleteFn(typeof data === 'number' ? { id: data } : obj(data)) },

    /** 新增/编辑宠物：{id?, ownerId, petType, name, breed, vaccineDate, licenseNo} */
    petSave: apiFn('/api/owner-archive/pet/save', 'POST', () => null),
    /** 删除宠物：{id} */
    petDelete: function (data) { return petDeleteFn(typeof data === 'number' ? { id: data } : obj(data)) },

    /** 变更记录：{ownerId}（也兼容直接传数字） */
    logList: function (data) {
      return logListFn(typeof data === 'number' ? { ownerId: data } : obj(data))
    },

    /** 业主本人档案：{owner, members, pets, vehicles, changeLogs} */
    me: apiGet('/api/owner-archive/me', () => null),

    /** 业主本人更新联系方式：{phone, emergencyContact}，返回更新后的 me */
    updateMe: apiFn('/api/owner-archive/updateMe', 'POST', () => null)
  }

  /* 兼容分组式调用：HL.api.ownerArchive.member.save(...) 等 */
  OWNER_ARCHIVE.member = { save: OWNER_ARCHIVE.memberSave, remove: OWNER_ARCHIVE.memberDelete }
  OWNER_ARCHIVE.pet = { save: OWNER_ARCHIVE.petSave, remove: OWNER_ARCHIVE.petDelete }
  OWNER_ARCHIVE.log = { list: OWNER_ARCHIVE.logList }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  window.HL.api.ownerArchive = OWNER_ARCHIVE
  window.HL.api.owner_archive = OWNER_ARCHIVE
})(window)
