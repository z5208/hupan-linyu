/**
 * 重置演示数据：重新导入 sql/data.sql（结构不变），保证端到端测试可重复运行。
 * 连接信息读取 src/main/resources/db.properties（缺省回退 db.properties.example）。
 * 用法：node scripts/reset-db.mjs
 */
import { readFileSync, existsSync } from 'node:fs'
import { resolve, dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const confDir = resolve(root, 'src', 'main', 'resources')
const confFile = ['db.properties', 'db.properties.example']
  .map((f) => join(confDir, f))
  .find((f) => existsSync(f))

if (!confFile) {
  console.error('未找到 db.properties / db.properties.example')
  process.exit(1)
}

const conf = {}
for (const line of readFileSync(confFile, 'utf8').split(/\r?\n/)) {
  const m = /^\s*([^#=]+?)\s*=\s*(.*)$/.exec(line)
  if (m) conf[m[1]] = m[2]
}

const url = conf['db.url'] || ''
const dbName = (/jdbc:mysql:\/\/[^/]+\/([^?]+)/.exec(url) || [])[1]
if (!dbName) {
  console.error('无法从 db.url 解析数据库名:', url)
  process.exit(1)
}

// 定位 mysql 客户端
const candidates = [
  'mysql',
  'C:/Program Files/MySQL/MySQL Server 26.7/bin/mysql.exe',
  'C:/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe'
]
const mysqlBin = candidates.find((c) => {
  if (c === 'mysql') return spawnSync('mysql', ['--version'], { stdio: 'ignore' }).status === 0
  return existsSync(c)
})
if (!mysqlBin) {
  console.error('未找到 mysql 客户端，请手动执行：mysql -u<user> -p < sql/data.sql')
  process.exit(1)
}

const dataFile = resolve(root, 'sql', 'data.sql')
console.log(`重置数据库：${dbName}  <-  sql/data.sql`)
const result = spawnSync(
  mysqlBin,
  ['-u' + conf['db.username'], '--default-character-set=utf8mb4', dbName],
  {
    input: readFileSync(dataFile),
    env: { ...process.env, MYSQL_PWD: conf['db.password'] || '' },
    stdio: ['pipe', 'inherit', 'inherit']
  }
)

if (result.status === 0) {
  console.log('✅ 演示数据已重置')
} else {
  console.error(`❌ 重置失败（exit=${result.status}）`)
  process.exit(1)
}