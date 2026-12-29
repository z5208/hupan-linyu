/** 统一各 Servlet 的 int 参数解析到 BaseServlet（优化13）。用法：node scripts/patch-params.mjs */
import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const javaDir = resolve(root, 'src', 'main', 'java', 'com', 'hupanlinyu')

// 1) BaseServlet 增加 intParam
{
  const f = resolve(javaDir, 'controller', 'BaseServlet.java')
  let s = readFileSync(f, 'utf8')
  if (!s.includes('protected int intParam(')) {
    s = s.replace(
      `    /** 读取请求 JSON body（读取失败返回空对象，参数默认走 JSON） */`,
      `    /** 读取整数参数：优先 query string，非法/缺省返回默认值 */
    protected int intParam(HttpServletRequest req, String key, int def) {
        String v = param(req, key);
        if (v == null || v.isEmpty()) {
            return def;
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** 读取请求 JSON body（读取失败返回空对象，参数默认走 JSON） */`
    )
    writeFileSync(f, s, 'utf8')
    console.log('BaseServlet: 已增加 intParam')
  }
}

// 2) 删除各 Servlet 中重复的私有 intParam(req,key,def)
const targets = ['WarehouseServlet.java', 'ArchiveServlet.java', 'EvaluationServlet.java', 'MessageServlet.java']
for (const name of targets) {
  const f = resolve(javaDir, 'controller', name)
  let s = readFileSync(f, 'utf8')
  const re = /\n    private int intParam\(HttpServletRequest req, String key, int def\) \{[\s\S]*?\n    \}\n/
  if (re.test(s)) {
    s = s.replace(re, '\n')
    // 清理可能残留的多余空行
    s = s.replace(/\n{3,}/g, '\n\n')
    writeFileSync(f, s, 'utf8')
    console.log(`${name}: 已移除重复 intParam`)
  } else {
    console.log(`${name}: 无重复 intParam`)
  }
}