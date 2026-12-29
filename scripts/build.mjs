/**
 * 一键构建（无 Maven 环境）：下载依赖 -> 编译 -> 打包 WAR。
 * 产物：target/hupan-linyu.war（部署到 Tomcat webapps 即可运行）
 * 用法：node scripts/build.mjs
 */
import { spawnSync } from 'node:child_process'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const node = process.execPath

const steps = [
  ['依赖下载', 'fetch-libs.mjs'],
  ['源码编译', 'compile.mjs'],
  ['打包 WAR', 'build-war.mjs']
]

for (const [label, script] of steps) {
  console.log(`\n===== ${label}：${script} =====`)
  const r = spawnSync(node, [resolve(root, 'scripts', script)], { stdio: 'inherit', cwd: root })
  if (r.status !== 0) {
    console.error(`\n❌ 构建中止：${label} 失败`)
    process.exit(r.status || 1)
  }
}
console.log('\n✅ 构建完成：target/hupan-linyu.war')
console.log('   部署：复制到 Tomcat webapps 目录后启动 Tomcat')
console.log('   或使用 Maven：mvn clean package')