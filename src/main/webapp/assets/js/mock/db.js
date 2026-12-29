/*!
 * 内存数据库（模拟 MySQL）：单例 + localStorage 持久化
 * 所有集合读写必须经过本模块，保证刷新后演示数据不丢失
 */
(function (window) {
  'use strict'
  const store = window.HL.store
  const DB_KEY = 'hly_db'
  const CURRENT_VERSION = 1

  const clone = (v) => (v == null ? v : JSON.parse(JSON.stringify(v)))

  function fresh() {
    const seed = window.HL.SEED()
    store.set(DB_KEY, seed)
    return seed
  }

  function load() {
    const saved = store.get(DB_KEY)
    if (saved && saved.version === CURRENT_VERSION) return saved
    return fresh()
  }

  const db = load()

  const commit = () => store.set(DB_KEY, db)

  const nextId = (key) => {
    const seq = db.sequence || (db.sequence = {})
    seq[key] = (seq[key] || 0) + 1
    return seq[key]
  }

  const findOne = (key, pred) => clone(db[key].find(pred) || null)
  const findMany = (key, pred) => clone(pred ? db[key].filter(pred) : db[key])

  const insert = (key, record) => {
    db[key].push(record)
    commit()
    return clone(record)
  }

  const update = (key, id, patch) => {
    const idx = db[key].findIndex((r) => r.id === id)
    if (idx === -1) return null
    db[key][idx] = Object.assign({}, db[key][idx], patch)
    commit()
    return clone(db[key][idx])
  }

  const remove = (key, id) => {
    const idx = db[key].findIndex((r) => r.id === id)
    if (idx === -1) return false
    db[key].splice(idx, 1)
    commit()
    return true
  }

  /** 重置演示数据 */
  const reset = () => {
    const seed = window.HL.SEED()
    Object.keys(seed).forEach((k) => { db[k] = seed[k] })
    commit()
    return db
  }

  window.HL = window.HL || {}
  Object.assign(window.HL, {
    DB: db,
    db: { commit, nextId, findOne, findMany, insert, update, remove, reset, clone }
  })
})(window)