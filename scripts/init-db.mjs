/**
 * 初始化数据库：依次执行 sql/schema.sql 与 sql/data.sql（会重建表并导入演示数据）。
 * 已有数据库且只想重置数据时用 scripts/reset-db.mjs。
 * 用法：node scripts/init-db.mjs
 */
import { readFileSync, existsSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const confDir = resolve(root, 'src', 'main', 'resources')
const confFile = ['db.properties', 'db.properties.example']
  .map((f) => resolve(confDir, f))
  .find((f) => existsSync(f))
if (!confFile) { console.error('未找到 db.properties'); process.exit(1) }
const conf = {}
for (const line of readFileSync(confFile, 'utf8').split(/\r?\n/)) {
  const m = /^\s*([^#=]+?)\s*=\s*(.*)$/.exec(line)
  if (m) conf[m[1]] = m[2]
}
const url = conf['db.url'] || ''
const dbName = (/jdbc:mysql:\/\/[^/]+\/([^?]+)/.exec(url) || [])[1]
if (!dbName) { console.error('无法解析数据库名'); process.exit(1) }
const candidates = ['mysql', 'C:/Program Files/MySQL/MySQL Server 26.7/bin/mysql.exe', 'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe']
const mysqlBin = candidates.find((c) => (c === 'mysql' ? spawnSync('mysql', ['--version'], { stdio: 'ignore' }).status === 0 : existsSync(c)))
if (!mysqlBin) { console.error('未找到 mysql 客户端'); process.exit(1) }

const env = { ...process.env, MYSQL_PWD: conf['db.password'] || '' }
for (const f of ['schema.sql', 'data.sql']) {
  const file = resolve(root, 'sql', f)
  console.log(`执行 ${f} -> ${dbName}`)
  const r = spawnSync(mysqlBin, ['-u' + conf['db.username'], '--default-character-set=utf8mb4', dbName], {
    input: readFileSync(file), env, stdio: ['pipe', 'inherit', 'inherit']
  })
  if (r.status !== 0) { console.error(`❌ ${f} 执行失败（exit=${r.status}）`); process.exit(1) }
}
console.log('✅ 数据库结构与演示数据已初始化')
