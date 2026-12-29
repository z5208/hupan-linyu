/*!
 * 请求层封装：Mock（内存库）与真实后端（Servlet /api/*）双模式。
 * USE_MOCK=true  纯前端演示（file:// 直接打开或静态服务器）
 * USE_MOCK=false 对接后端（部署于 Tomcat，页面经 AuthFilter 鉴权）
 * 统一响应结构：{code:0 成功, msg, data}；失败抛 BizError。
 * v2：非 GET 请求自动携带 X-CSRF-Token（双提交 Cookie），附件上传走 multipart。
 */
(function (window) {
  'use strict'

  const USE_MOCK = false

  class BizError extends Error {
    constructor(message, code) {
      super(message)
      this.code = code || 500
    }
  }

  const delay = (ms) => new Promise((r) => setTimeout(r, ms || 180 + Math.random() * 140))

  /** 把业务处理器包装为 Mock 接口（模拟延迟 + 统一错误） */
  function mock(handler) {
    return async (...args) => {
      await delay()
      try {
        return await handler(...args)
      } catch (err) {
        if (err instanceof BizError) throw err
        throw new BizError(err && err.message ? err.message : '服务器繁忙，请稍后重试', 500)
      }
    }
  }

  /** 接口基址：由 utils.js 推导的 Web 上下文路径（如 /hupan-linyu）；静态/file:// 场景为空串 */
  const API_BASE = (window.HL && window.HL.CTX) || ''

  /**
   * 标量参数接口的参数名映射：页面调用形式为 detail(1) / dutyByDate('2026-01-01') 等，
   * 后端以对象接收，此处统一归一化为 {参数名: 值}，避免后端读不到参数。
   */
  const SCALAR_PARAM = {
    '/api/order/detail': 'id',
    '/api/archive/detail': 'id',
    '/api/schedule/duty': 'date',
    '/api/schedule/mine': 'workerId',
    '/api/dashboard/duty': 'date',
    '/api/user/toggle': 'id'
  }

  function normalizeParams(url, data) {
    const key = SCALAR_PARAM[url]
    if (!key) return data
    if (data === undefined || data === null) {
      const empty = {}
      empty[key] = ''
      return empty
    }
    if (typeof data === 'object') return data
    const wrapped = {}
    wrapped[key] = data
    return wrapped
  }

  /** 读取 CSRF 令牌（登录时后端下发 Cookie） */
  function csrfToken() {
    const m = /(?:^|;\s*)HL_CSRF=([^;]+)/.exec(document.cookie || '')
    return m ? decodeURIComponent(m[1]) : ''
  }

  /** 会话过期统一处理：清本地登录态并跳登录页 */
  function handleUnauthorized() {
    if (window.HL.store && window.HL.rel) {
      window.HL.store.remove('hly_token')
      window.HL.store.remove('hly_user')
      if (!/login\.html$/.test(location.pathname)) {
        const back = encodeURIComponent(location.pathname + location.search)
        location.replace(window.HL.rel('login.html') + '?redirect=' + back)
      }
    }
  }

  /** 真实请求：jQuery $.ajax -> Servlet；POST 走 JSON body，GET 走 query string */
  function realRequest(url, method, data) {
    return new Promise((resolve, reject) => {
      const isGet = (method || 'POST') === 'GET'
      const payload = normalizeParams(url, data)
      const headers = {}
      if (!isGet) {
        const token = csrfToken()
        if (token) headers['X-CSRF-Token'] = token
      }
      $.ajax({
        url: API_BASE + url,
        method: method || 'POST',
        data: isGet ? (payload || {}) : JSON.stringify(payload || {}),
        contentType: isGet ? undefined : 'application/json',
        dataType: 'json',
        timeout: 15000,
        headers: headers
      })
        .done((res) => {
          if (res && res.code === 0) {
            resolve(res.data)
            return
          }
          if (res && res.code === 401) {
            handleUnauthorized()
          }
          reject(new BizError(res && res.msg ? res.msg : '服务器返回错误', res && res.code))
        })
        .fail((xhr) => {
          if (xhr.status === 401) {
            handleUnauthorized()
          }
          reject(new BizError('无法连接服务器（' + xhr.status + '），请确认后端已启动', xhr.status || 0))
        })
    })
  }

  /** 文件上传（multipart）：返回 {id,url,fileName,fileSize} */
  function realUpload(file, bizType, bizId) {
    return new Promise((resolve, reject) => {
      const fd = new FormData()
      fd.append('file', file)
      fd.append('bizType', bizType || 'repair_order')
      if (bizId) fd.append('bizId', String(bizId))
      $.ajax({
        url: API_BASE + '/api/upload',
        method: 'POST',
        data: fd,
        processData: false,
        contentType: false,
        dataType: 'json',
        timeout: 60000,
        headers: { 'X-CSRF-Token': csrfToken() }
      })
        .done((res) => {
          if (res && res.code === 0) resolve(res.data)
          else reject(new BizError(res && res.msg ? res.msg : '上传失败', res && res.code))
        })
        .fail((xhr) => reject(new BizError('上传失败（' + xhr.status + '）', xhr.status || 0)))
    })
  }

  /** 接口工厂：同时注册 Mock 实现与后端路由 */
  function apiFn(url, method, mockHandler) {
    const mockFn = mock(mockHandler)
    return function (data) {
      return USE_MOCK ? mockFn(data) : realRequest(url, method, data)
    }
  }

  /** GET 查询接口（data 作为 query string） */
  function apiGet(url, mockHandler) {
    const mockFn = mock(mockHandler)
    return function (data) {
      return USE_MOCK ? mockFn(data) : realRequest(url, 'GET', data)
    }
  }

  /** 导出下载地址（浏览器直接跳转即触发下载） */
  function exportUrl(path, params) {
    const qs = []
    Object.keys(params || {}).forEach((k) => {
      const v = params[k]
      if (v !== undefined && v !== null && v !== '') {
        qs.push(encodeURIComponent(k) + '=' + encodeURIComponent(v))
      }
    })
    return API_BASE + path + (qs.length ? '?' + qs.join('&') : '')
  }

  window.HL = window.HL || {}
  Object.assign(window.HL, {
    USE_MOCK,
    BizError,
    mock,
    apiFn,
    apiGet,
    realRequest,
    realUpload,
    csrfToken,
    exportUrl
  })
})(window)