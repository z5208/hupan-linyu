/**
 * 生成"扫码报修"二维码图片（P2-13）。
 * 用法：
 *   node scripts/gen-qr.mjs                                  # 默认 localhost
 *   HL_PUBLIC_URL=https://xxx.example.com/hupan-linyu/ node scripts/gen-qr.mjs
 * 输出：src/main/webapp/assets/images/qr-report.png
 */
import QRCode from 'qrcode'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const url = process.env.HL_PUBLIC_URL || 'http://localhost:8091/hupan-linyu/'
const out = resolve(root, 'src', 'main', 'webapp', 'assets', 'images', 'qr-report.png')

await QRCode.toFile(out, url, {
  width: 260,
  margin: 1,
  color: { dark: '#0e7490', light: '#ffffff' }
})
console.log(`✅ 二维码已生成：${out}`)
console.log(`   内容：${url}`)
console.log('   部署到公网后，用 HL_PUBLIC_URL 重新生成即可（二维码指向的地址会变）')