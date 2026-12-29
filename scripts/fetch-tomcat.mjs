/**
 * 下载 Apache Tomcat 11（Jakarta EE 11；供本地端到端验证）。
 * 多源回退：华为云镜像 / Apache 官方 archive。
 * 用法：node scripts/fetch-tomcat.mjs
 */
import { mkdirSync, statSync, createWriteStream } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'
import https from 'node:https'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const outDir = resolve(root, 'tools')
const dest = resolve(outDir, 'apache-tomcat-11.0.27-windows-x64.zip')
mkdirSync(outDir, { recursive: true })

const TOMCAT_VERSION = '11.0.27'

const SOURCES = [
  `https://repo.huaweicloud.com/apache/tomcat/tomcat-11/v${TOMCAT_VERSION}/bin/apache-tomcat-${TOMCAT_VERSION}-windows-x64.zip`,
  `https://archive.apache.org/dist/tomcat/tomcat-11/v${TOMCAT_VERSION}/bin/apache-tomcat-${TOMCAT_VERSION}-windows-x64.zip`
]

function download(url) {
  return new Promise((resolvePromise, reject) => {
    const req = https.get(url, { timeout: 60000 }, (res) => {
      if (res.statusCode >= 400) {
        res.resume()
        reject(new Error(`HTTP ${res.statusCode}`))
        return
      }
      const ws = createWriteStream(dest)
      res.pipe(ws)
      ws.on('finish', () => resolvePromise())
      ws.on('error', reject)
    })
    req.on('error', reject)
    req.on('timeout', () => req.destroy(new Error('timeout')))
  })
}

async function run() {
  for (const url of SOURCES) {
    try {
      console.log(`尝试: ${url}`)
      await download(url)
      const size = statSync(dest).size
      if (size > 1000000) {
        console.log(`✅ 下载完成: ${dest} (${(size / 1024 / 1024).toFixed(1)} MB)`)
        return
      }
    } catch (e) {
      console.log(`  失败: ${e.message}`)
    }
  }
  console.error('❌ 所有源均下载失败')
  process.exit(1)
}
run()