/**
 * WAR 打包脚本（无 Maven 环境）：组装 webapp + 编译产物 + 依赖库 -> target/hupan-linyu.war
 * 前置：node scripts/fetch-libs.mjs && node scripts/compile.mjs
 * 用法：node scripts/build-war.mjs
 */
import { cpSync, mkdirSync, rmSync, existsSync, readdirSync } from 'node:fs'
import { resolve, dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const webapp = resolve(root, 'src', 'main', 'webapp')
const classes = resolve(root, 'out', 'classes')
const resources = resolve(root, 'src', 'main', 'resources')
const libDir = resolve(root, 'lib')
const buildDir = resolve(root, 'target', 'war-webapp')
const warOut = resolve(root, 'target', 'hupan-linyu.war')

if (!existsSync(webapp) || !existsSync(classes)) {
  console.error('缺少 webapp 或 out/classes，请先执行 node scripts/compile.mjs')
  process.exit(1)
}

rmSync(buildDir, { recursive: true, force: true })
mkdirSync(buildDir, { recursive: true })

// 1) 前端与 WEB-INF
cpSync(webapp, buildDir, { recursive: true })
console.log('[1/4] webapp 已组装')

// 2) 编译产物
cpSync(classes, resolve(buildDir, 'WEB-INF', 'classes'), { recursive: true })
// 3) 资源文件（db.properties / logback.xml 等全部配置）
if (existsSync(resources)) {
  cpSync(resources, resolve(buildDir, 'WEB-INF', 'classes'), { recursive: true })
  // 示例配置不随包发布
  const example = resolve(buildDir, 'WEB-INF', 'classes', 'db.properties.example')
  if (existsSync(example)) rmSync(example, { force: true })
}
console.log('[2/4] classes 已组装')

// 4) 运行依赖（Servlet/JSP API 由 Tomcat 提供，其余进 WEB-INF/lib）
const libOut = resolve(buildDir, 'WEB-INF', 'lib')
mkdirSync(libOut, { recursive: true })
for (const f of readdirSync(libDir)) {
  if (f.includes('gson') || f.includes('mysql-connector') || f.includes('HikariCP') || f.includes('slf4j') || f.includes('logback')) {
    cpSync(resolve(libDir, f), resolve(libOut, f))
  }
}
console.log('[3/4] lib 已组装')

// 5) jar 打包为 WAR
rmSync(warOut, { force: true })
const result = spawnSync('jar', ['cf', warOut, '-C', buildDir, '.'], { stdio: 'inherit' })
if (result.status === 0 && existsSync(warOut)) {
  console.log(`[4/4] ✅ WAR 已生成：${warOut}`)
} else {
  console.error('❌ WAR 打包失败')
  process.exit(1)
}