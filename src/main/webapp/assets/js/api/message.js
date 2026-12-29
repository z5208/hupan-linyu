/*!
 * 站内消息 API：/api/message/{list|unread|read|readAll}
 * 接收人一律由后端从 Session 取，前端不传 recipientId。
 */
(function (window) {
  'use strict'
  const { apiGet, apiFn, mock } = window.HL

  const MESSAGE = {
    /** 消息列表（unread 为 true 时只看未读） */
    list: apiGet('/api/message/list', () => ({ list: [], total: 0, unread: 0 })),

    /** 未读数（顶栏铃铛） */
    unread: apiGet('/api/message/unread', () => ({ unread: 0 })),

    /** 标记单条已读 */
    read: apiFn('/api/message/read', 'POST', () => '已读'),

    /** 全部已读 */
    readAll: apiFn('/api/message/readAll', 'POST', () => '已全部标为已读')
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { message: MESSAGE })
  void mock
})(window)