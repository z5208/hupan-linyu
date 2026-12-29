/*!
 * 附件上传 API：POST /api/upload（multipart）
 * 返回 {id, url, fileName, fileSize}；url 需经 HL.fileUrl() 拼接上下文前缀后访问。
 */
(function (window) {
  'use strict'
  const { BizError, USE_MOCK, realUpload } = window.HL

  const UPLOAD = {
    /**
     * 上传文件
     * @param {File} file
     * @param {string} bizType repair_order / archive / notice
     * @param {number} [bizId]
     */
    upload: function (file, bizType, bizId) {
      if (!file) return Promise.reject(new BizError('未选择文件'))
      if (file.size > 10 * 1024 * 1024) return Promise.reject(new BizError('文件超过 10MB 限制'))
      if (USE_MOCK) {
        return new Promise((resolve) => {
          const reader = new FileReader()
          reader.onload = (e) => resolve({
            id: Date.now() % 100000, url: e.target.result, fileName: file.name, fileSize: file.size
          })
          reader.readAsDataURL(file)
        })
      }
      return realUpload(file, bizType, bizId)
    }
  }

  window.HL = window.HL || {}
  window.HL.api = window.HL.api || {}
  Object.assign(window.HL.api, { upload: UPLOAD })
})(window)