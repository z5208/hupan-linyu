/**
 * 下载连接池与日志依赖到 lib/（供无 Maven 环境的 javac 编译与 WAR 打包）。
 * 用法：node scripts/fetch-extra-libs.mjs
 */
import https from 'node:https'
import fs from 'node:fs'

const dir = 'D:/work/hupan-linyu/lib/'

const libs = [
  ['https://repo1.maven.org/maven2/com/zaxxer/HikariCP/5.1.0/HikariCP-5.1.0.jar', 'HikariCP-5.1.0.jar'],
  ['https://repo1.maven.org/maven2/org/slf4j/slf4j-api/2.0.13/slf4j-api-2.0.13.jar', 'slf4j-api-2.0.13.jar'],
  ['https://repo1.maven.org/maven2/ch/qos/logback/logback-classic/1.5.6/logback-classic-1.5.6.jar', 'logback-classic-1.5.6.jar'],
  ['https://repo1.maven.org/maven2/ch/qos/logback/logback-core/1.5.6/logback-core-1.5.6.jar', 'logback-core-1.5.6.jar']
]

function get(url, redirects = 0) {
  return new Promise((resolve, reject) => {
    if (redirects > 6) {
      reject(new Error('too many redirects'))
      return
    }
    https.get(url, { timeout: 60000, headers: { 'User-Agent': 'Mozilla/5.0' } }, (res) => {
      if (res.statusCode >= 300 && res.statusCode < 400 && res.headers.location) {
        res.resume()
        resolve(get(res.headers.location, redirects + 1))
        return
      }
      if (res.statusCode !== 200) {
        res.resume()
        reject(new Error('HTTP ' + res.statusCode))
        return
      }
      resolve(res)
    }).on('error', reject).on('timeout', function () {
      this.destroy(new Error('timeout'))
    })
  })
}

for (const [url, name] of libs) {
  const dest = dir + name
  if (fs.existsSync(dest) && fs.statSync(dest).size > 10000) {
    console.log('已有: ' + name)
    continue
  }
  try {
    const stream = await get(url)
    await new Promise((resolve, reject) => {
      const ws = fs.createWriteStream(dest)
      stream.pipe(ws)
      ws.on('finish', resolve)
      ws.on('error', reject)
      stream.on('error', reject)
    })
    console.log('✅ ' + name + ' (' + Math.round(fs.statSync(dest).size / 1024) + ' KB)')
  } catch (e) {
    console.log('❌ ' + name + ' ' + e.message)
  }
}
console.log('完成')