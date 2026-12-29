/**
 * 无 Maven 环境的编译脚本：javac 编译 src/main/java 全部源码到 out/classes。
 * 依赖 jar 位于 lib/（node scripts/fetch-libs.mjs 下载）。
 * 用法：node scripts/compile.mjs
 */
import { readdirSync, existsSync, mkdirSync, statSync } from 'node:fs'
import { resolve, dirname, extname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const javaDir = resolve(root, 'src', 'main', 'java')
const outDir = resolve(root, 'out', 'classes')
const libJars = resolve(root, 'lib', '*')

function collect(dir, out = []) {
  for (const name of readdirSync(dir)) {
    const full = join(dir, name)
    if (statSync(full).isDirectory()) collect(full, out)
    else if (extname(full) === '.java') out.push(full)
  }
  return out
}

if (!existsSync(javaDir)) {
  console.error('未找到源码目录: src/main/java')
  process.exit(1)
}
mkdirSync(outDir, { recursive: true })

const sources = collect(javaDir)
console.log(`Java 源文件：${sources.length} 个\n编译中...`)

// 平台 jar 分隔符
const sep = process.platform === 'win32' ? ';' : ':'
const result = spawnSync('javac', [
  '-encoding', 'UTF-8',
  // Tomcat 11 要求 Java 17+；按 Java 17 目标编译（本机 JDK 25 亦可运行）
  '--release', '17',
  '-Xlint:-options',
  '-cp', `${libJars}${sep}${javaDir}`,
  '-d', outDir,
  ...sources
], { stdio: 'inherit' })

if (result.status === 0) {
  console.log(`\n✅ 编译成功：${sources.length} 个源文件 -> out/classes`)
} else {
  console.error(`\n❌ 编译失败（exit=${result.status}）`)
}
process.exit(result.status || 0)