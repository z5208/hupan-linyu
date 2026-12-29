/**
 * 依赖库下载脚本：从 Maven 仓库（含国内镜像回退）下载编译/运行所需 jar 到 lib/。
 * 用法：node scripts/fetch-libs.mjs
 * 说明：后端依赖同时声明于 pom.xml（Maven/IDEA 构建）；本脚本用于无 Maven 环境的
 *       本地 javac 编译（scripts/compile.mjs）与 WEB-INF/lib 手工部署。
 */
import { mkdirSync, existsSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import https from 'node:https'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const libDir = resolve(root, 'lib')
mkdirSync(libDir, { recursive: true })

const MIRRORS = [
  'https://repo1.maven.org/maven2',
  'https://maven.aliyun.com/repository/central',
  'https://mirrors.cloud.tencent.com/maven/maven2'
]

const LIBS = [
  // Jakarta Servlet 6.1 / JSP 4.0：Tomcat 10.1+ / 11 使用 jakarta.* 命名空间
  { file: 'jakarta.servlet-api-6.1.0.jar', path: 'jakarta/servlet/jakarta.servlet-api/6.1.0/jakarta.servlet-api-6.1.0.jar' },
  { file: 'jakarta.servlet.jsp-api-4.0.0.jar', path: 'jakarta/servlet/jsp/jakarta.servlet.jsp-api/4.0.0/jakarta.servlet.jsp-api-4.0.0.jar' },
  { file: 'gson-2.10.1.jar', path: 'com/google/code/gson/gson/2.10.1/gson-2.10.1.jar' },
  { file: 'mysql-connector-j-8.3.0.jar', path: 'com/mysql/mysql-connector-j/8.3.0/mysql-connector-j-8.3.0.jar' }
]

function download(url, dest) {
  return new Promise((resolvePromise, reject) => {
    const req = https.get(url, { timeout: 30000 }, (res) => {
      if (res.statusCode >= 400) { req.destroy(); reject(new Error(`HTTP ${res.statusCode}`)); return }
      const chunks = []
      res.on('data', (c) => chunks.push(c))
      res.on('end', () => {
        writeFileSync(dest, Buffer.concat(chunks))
        resolvePromise()
      })
    })
    req.on('error', (e) => { req.destroy(e); reject(e) })
    req.on('timeout', () => { req.destroy(new Error('timeout')) })
  })
}

let ok = 0
for (const lib of LIBS) {
  const dest = resolve(libDir, lib.file)
  if (existsSync(dest) && !process.argv.includes('--force')) {
    console.log(`[已有] ${lib.file}`)
    ok++
    continue
  }
  let done = false
  for (const mirror of MIRRORS) {
    const url = `${mirror}/${lib.path}`
    try {
      await download(url, dest)
      console.log(`[OK] ${lib.file}  <-  ${mirror}`)
      done = true
      break
    } catch (e) {
      console.log(`[重试] ${lib.file}  <-  ${mirror}  (${e.message})`)
    }
  }
  if (done) ok++
  else console.log(`[失败] ${lib.file} 所有镜像均不可达`)
}
console.log(`\n完成：${ok}/${LIBS.length}`)