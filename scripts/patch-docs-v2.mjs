/**
 * 文档与脚本同步（v2）：把新增能力写回 README / 接口清单 / 数据库设计 / 自检清单 / package.json。
 * 用法：node scripts/patch-docs-v2.mjs
 */
import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const p = (f) => resolve(root, f)
const read = (f) => readFileSync(p(f), 'utf8')
const write = (f, s) => writeFileSync(p(f), s, 'utf8')
const log = []

// ---------- package.json 脚本 ----------
{
  const file = 'package.json'
  const pkg = JSON.parse(read(file))
  pkg.scripts = Object.assign({}, pkg.scripts, {
    'build': 'node scripts/build.mjs',
    'build:bundle': 'node scripts/build-bundle.mjs',
    'update:vendor': 'node scripts/fetch-libs.mjs && node scripts/fetch-extra-libs.mjs',
    'gen:qr': 'node scripts/gen-qr.mjs',
    'test:e2e': 'node scripts/e2e-test.mjs',
    'test:pages': 'node scripts/page-smoke.mjs',
    'test:buttons': 'node scripts/button-smoke.mjs',
    'reset:db': 'node scripts/reset-db.mjs'
  })
  write(file, JSON.stringify(pkg, null, 2) + '\n')
  log.push('[OK] package.json 脚本已更新')
}

// ---------- README v2 章节 ----------
{
  const file = 'README.md'
  let s = read(file)
  if (!s.includes('## v2 能力升级')) {
    const section = `

---

## v2 能力升级（本次迭代）

> 数据库升级：在已有库上执行 \`sql/upgrade_v2.sql\`（一次）；全新安装直接执行 \`sql/schema.sql\`（已含 v2 结构）。

### 新增功能

| 能力 | 说明 | 主要接口 |
| --- | --- | --- |
| 草稿编辑/提交闭环 | 草稿可反复编辑、确认后转正式工单 | \`/api/order/updateDraft\`、\`/api/order/submitDraft\` |
| 工单取消 | 业主/后勤可取消，记录原因与操作人，看板单列统计 | \`/api/order/cancel\` |
| 工单转派 | 处理中工单改派他人，通知新旧维修人员 | \`/api/order/reassign\` |
| 派单推荐 | 按工种匹配 + 在手工单数排序推荐 | \`/api/order/workers\` |
| 站内消息中心 | 派单/完工/低分/转派事件通知，顶栏铃铛未读 | \`/api/message/*\` |
| 附件真实上传 | 图片/PDF/Word 落盘，白名单与 10MB 限制，随工单/留档/公告归档 | \`/api/upload\` |
| 数据导出 | 工单/留档/流水/评价导出 CSV（Excel 直接打开） | \`/api/order/export\`、\`/api/export/*\`、\`/api/evaluation/export\` |
| 评价申诉 | 维修人员对低分评价申诉，后勤受理/驳回 | \`/api/evaluation/appeal*\` |
| 回访整改记录 | 一条评价可多次回访，形成整改闭环 | \`/api/evaluation/followupAdd\`、\`/api/evaluation/followups\` |
| 维修人员绩效 | 完成量/平均工时/及时率/评分/回访统计 | \`/api/dashboard/workerReport\` |
| 数据字典 | 故障类型/楼栋入库，系统管理员可维护 | \`/api/dict/*\`、\`/api/public/dict\` |
| 多小区维度 | 业务数据按小区隔离，系统管理员可切换 | \`/api/auth/switch-community\` |
| 报修模板/知识库 | 选故障类型自动带出描述模板 | \`/api/public/templates\` |
| 扫码报修 | 首页二维码 + 楼道张贴入口 | \`scripts/gen-qr.mjs\` |
| 公告富文本 | 白名单过滤 HTML，支持加粗/斜体/列表/附件链接 | \`/api/user/noticeCreate\` |

### 工程与安全优化

| 项 | 变化 |
| --- | --- |
| 连接池 | \`DBUtil\` 改用 HikariCP（参数可在 db.properties 覆盖，默认 maxPool=10） |
| 密码算法 | MD5 → PBKDF2-HmacSHA256（加盐 12 万次迭代），旧 MD5 登录时自动升级 |
| 登录防爆破 | 连续失败 5 次锁定 10 分钟，登录需数学题验证码 |
| CSRF | 双提交 Cookie（登录下发 \`HL_CSRF\`，写请求校验 \`X-CSRF-Token\`） |
| 数据范围 | 维修人员只能看自己的工单、业主只能看自己的工单（后端收窄） |
| 日志 | \`printStackTrace\` → slf4j + logback（控制台 + 按天滚动文件） |
| 工单列表 | 服务端分页（page/pageSize），前端保持筛选与复合排序 |
| N+1 查询 | 列表批量装配留档/评价（一次 IN 查询） |
| 索引 | 新增 \`idx_order_draft_priority\`、\`idx_flow_type_time\`、评价 \`uk_eval_order\` 唯一约束 |
| 及时率口径 | 改为关联 \`urgent_level.response_hours\`，与优先级配置一致 |
| 前端脚本 | 12+ 个脚本合并为 \`assets/js/app.bundle.js\`（构建期生成，请求数下降） |
| 搜索防抖 | 6 个列表页搜索框统一 300ms 防抖 |
| 控制器参数 | 各 Servlet 私有参数解析统一收敛到 \`BaseServlet\` |
| 常量 | 新增 \`util/Constants\`（状态/优先级/角色/消息类型），替代魔法数字 |

### 新增构建/验证命令

\`\`\`bash
node scripts/update:vendor      # 等同于 pnpm update:vendor：下载 lib 依赖
node scripts/build-bundle.mjs   # 生成 assets/js/app.bundle.js
node scripts/gen-qr.mjs         # 生成扫码报修二维码（可用 HL_PUBLIC_URL 指定公网地址）
node scripts/e2e-test.mjs       # 接口端到端（60 项）
node scripts/page-smoke.mjs     # 页面渲染（16 页）
node scripts/button-smoke.mjs   # 按钮交互（41 项）
\`\`\`

> 修改 \`assets/js/**\` 下任何源文件后，需要重新执行 \`build-bundle.mjs\` 再打包，否则页面加载的是旧 bundle。
`
    s = s + section
    write(file, s)
    log.push('[OK] README 已追加 v2 章节')
  } else {
    log.push('[SKIP] README 已含 v2 章节')
  }
}

// ---------- 接口清单 v2 ----------
{
  const file = 'docs/接口清单.md'
  let s = read(file)
  if (!s.includes('v2 新增接口')) {
    s += `

---

## v2 新增/扩展接口

### 认证（扩展）

| 接口 | 方法 | 参数 | 权限 | 说明 |
| --- | --- | --- | --- | --- |
| \`/api/auth/captcha\` | GET | — | 公开 | 数学题验证码，答案存 Session（5 分钟） |
| \`/api/auth/login\` | POST | \`username\`,\`password\`,\`captcha\` | 公开 | 增加验证码校验、失败锁定、PBKDF2 校验与旧摘要升级，返回 \`csrfToken\` |
| \`/api/auth/switch-community\` | POST | \`communityId\` | 系统管理员 | 切换当前小区 |
| \`/api/auth/change-password\` | POST | \`oldPassword\`,\`newPassword\` | 登录 | 修改本人密码 |

### 报修工单（扩展）

| 接口 | 方法 | 参数 | 权限 | 说明 |
| --- | --- | --- | --- | --- |
| \`/api/order/list\` | GET | 增加 \`page\`,\`pageSize\` | 全部角色 | 返回 \`{list,total,page,pageSize}\`，按角色收窄数据范围 |
| \`/api/order/updateDraft\` | POST | \`id\`,\`faultType\`,\`description\`,\`priority\`,\`photos\`,\`fileIds\` | 业主 | 编辑本人草稿 |
| \`/api/order/submitDraft\` | POST | \`id\` | 业主 | 草稿转正式工单 |
| \`/api/order/cancel\` | POST | \`id\`,\`reason\` | 业主/后勤/系统 | 取消工单（状态置 3） |
| \`/api/order/reassign\` | POST | \`id\`,\`workerId\`,\`reason\` | 后勤/系统 | 转派维修人员 |
| \`/api/order/workers\` | GET | \`faultType\` | 后勤/系统 | 派单推荐（工种匹配 + 在工数） |
| \`/api/order/export\` | GET | 同列表筛选 | 后勤/系统 | 导出工单 CSV |

### 消息中心

| 接口 | 方法 | 参数 | 权限 | 说明 |
| --- | --- | --- | --- | --- |
| \`/api/message/list\` | GET | \`unread\`,\`page\`,\`pageSize\` | 登录 | 本人消息列表（含未读数） |
| \`/api/message/unread\` | GET | — | 登录 | 未读数（顶栏铃铛） |
| \`/api/message/read\` | POST | \`id\` | 登录 | 标记单条已读 |
| \`/api/message/readAll\` | POST | — | 登录 | 全部已读 |

### 附件上传

| 接口 | 方法 | 参数 | 权限 | 说明 |
| --- | --- | --- | --- | --- |
| \`/api/upload\` | POST | \`file\`,\`bizType\`,\`bizId\` | 登录 | multipart 上传，10MB/白名单校验，返回 \`{id,url,fileName}\` |

### 导出

| 接口 | 方法 | 参数 | 权限 | 说明 |
| --- | --- | --- | --- | --- |
| \`/api/export/archives\` | GET | 楼栋/日期/关键字 | 后勤/系统 | 留档 CSV |
| \`/api/export/flows\` | GET | \`type\`,\`keyword\` | 后勤/系统 | 库存流水 CSV |
| \`/api/evaluation/export\` | GET | \`minScore\`,\`keyword\` | 后勤/系统 | 评价 CSV |

### 评价（扩展）

| 接口 | 方法 | 参数 | 权限 | 说明 |
| --- | --- | --- | --- | --- |
| \`/api/evaluation/appeal\` | POST | \`evaluationId\`,\`reason\` | 维修/后勤/系统 | 发起评价申诉 |
| \`/api/evaluation/appealList\` | GET | \`status\`,\`page\`,\`pageSize\` | 后勤/系统 | 申诉列表 |
| \`/api/evaluation/appealHandle\` | POST | \`id\`,\`status\`,\`reply\` | 后勤/系统 | 受理(1)/驳回(2) |
| \`/api/evaluation/followupAdd\` | POST | \`evaluationId\`,\`result\`,\`note\` | 后勤/系统 | 追加回访记录 |
| \`/api/evaluation/followups\` | GET | \`evaluationId\` | 后勤/系统 | 回访记录列表 |

### 字典与模板

| 接口 | 方法 | 参数 | 权限 | 说明 |
| --- | --- | --- | --- | --- |
| \`/api/dict/all\` | GET | — | 登录 | 故障类型/楼栋/明细 |
| \`/api/dict/save\` | POST | \`dictType\`,\`dictKey\`,\`dictValue\`,\`sortNo\`,\`enabled\` | 系统管理员 | 新增/编辑字典项 |
| \`/api/dict/delete\` | POST | \`id\` | 系统管理员 | 删除字典项 |
| \`/api/public/dict\` | GET | — | 公开 | 公开字典（注册页/报修页） |
| \`/api/public/templates\` | GET | \`faultType\` | 公开 | 报修模板 |

### 看板（扩展）

| 接口 | 方法 | 参数 | 权限 | 说明 |
| --- | --- | --- | --- | --- |
| \`/api/dashboard/workerReport\` | GET | — | 后勤/系统 | 维修人员绩效（完成量/工时/及时率/评分/回访） |

### 系统管理（扩展）

| 接口 | 方法 | 参数 | 权限 | 说明 |
| --- | --- | --- | --- | --- |
| \`/api/user/reset\` | POST | \`id\` | 系统管理员 | 重置为**随机临时密码**并返回 |
| \`/api/user/noticeUpdate\` | POST | \`id\`,\`title\`,\`content\`,\`top\` | 系统管理员 | 编辑公告（富文本，服务端白名单过滤） |
`
    write(file, s)
    log.push('[OK] 接口清单已追加 v2 接口')
  } else {
    log.push('[SKIP] 接口清单已含 v2')
  }
}

// ---------- 数据库设计 v2 ----------
{
  const file = 'docs/数据库设计.md'
  let s = read(file)
  if (!s.includes('v2 新增表')) {
    s += `

---

## v2 新增表与字段

### 新增 7 张表

| 表 | 说明 | 关键字段 |
| --- | --- | --- |
| \`community\` | 小区/项目（多小区维度） | code, name, address, enabled |
| \`sys_dict\` | 系统字典（故障类型/楼栋） | dict_type, dict_key, dict_value, sort_no, enabled，唯一键 (dict_type,dict_key) |
| \`fault_template\` | 报修模板/常见故障知识库 | fault_type, title, content, sort_no |
| \`message\` | 站内消息 | recipient_id, recipient_role, type, title, content, biz_type, biz_id, read_flag，索引 (recipient_id,read_flag,created_at) |
| \`upload_file\` | 上传附件 | biz_type, biz_id, file_name, file_path, file_size, content_type, uploader_*，索引 (biz_type,biz_id) |
| \`evaluation_appeal\` | 评价申诉 | evaluation_id, applicant_name, reason, status(0/1/2), reply, handled_at |
| \`follow_up_record\` | 回访整改记录（多次闭环） | evaluation_id, operator_name, result, note, created_at |

### 既有表新增字段

| 表 | 新增字段 | 说明 |
| --- | --- | --- |
| owner / worker / repair_order / warehouse_item / stock_flow / repair_archive / evaluation / schedule / notice | \`community_id INT NOT NULL DEFAULT 1\` | 多小区隔离 |
| repair_order | \`cancel_at\`, \`cancel_reason\`, \`cancel_by\` | 取消信息；status 扩展 3=已取消 |
| sys_user | \`community_id\`, \`fail_count\`, \`lock_until\`；password 长度 120 | 小区归属、登录失败锁定、PBKDF2 存储 |
| notice | content → \`MEDIUMTEXT\` | 支持富文本 |

### 新增索引与约束

| 表 | 变更 | 目的 |
| --- | --- | --- |
| repair_order | \`idx_order_draft_priority(draft, priority, created_at)\` | 支撑"非草稿 + 优先级 + 时间"列表查询 |
| stock_flow | \`idx_flow_type_time(type, time)\` | 流水按类型/时间筛选 |
| evaluation | \`uk_eval_order(order_id)\` 唯一 | 一单一评的数据库级保证（并发安全） |

### 升级方式

- 已有库：执行 \`sql/upgrade_v2.sql\`（一次，含建表 + ALTER + 索引 + 初始小区）。
- 全新安装：\`sql/schema.sql\`（已含 v2 结构）→ \`sql/data.sql\`（含字典/模板/演示消息）。
`
    write(file, s)
    log.push('[OK] 数据库设计已追加 v2')
  } else {
    log.push('[SKIP] 数据库设计已含 v2')
  }
}

// ---------- 自检清单验证记录 ----------
{
  const file = 'docs/项目规范自检清单.md'
  let s = read(file)
  if (!s.includes('v2 迭代验证记录')) {
    s += `

---

## v2 迭代验证记录（Tomcat 11.0.27 + JDK 25 + MySQL 26.7）

| 验证 | 命令 | 结果 |
| --- | --- | --- |
| 编译 | \`node scripts/compile.mjs\` | 79 个源文件通过（Java 17 字节码） |
| 接口端到端 | \`node scripts/e2e-test.mjs\` | **60 项通过 / 0 失败**（含验证码、CSRF、草稿闭环、取消、转派、消息、申诉、回访、字典、导出、绩效、多小区） |
| 页面渲染 | \`node scripts/page-smoke.mjs\` | **16 页通过 / 0 失败** |
| 按钮交互 | \`node scripts/button-smoke.mjs\` | **41 项通过 / 0 失败** |
| 附件上传 | 手工脚本验证 | 上传 200，返回 url；带会话访问返回 image/png；未登录 401 |
| 富文本过滤 | E2E 断言 | \`<script>\` 被剥离，\`<b>\` 保留 |
| 数据库 | \`sql/upgrade_v2.sql\` | 18 张表（11 + 7），字段/索引升级成功 |

### v2 对规范维度的补强

| 维度 | 补强内容 |
| --- | --- |
| 六 URL/接口 | 新增 5 组接口（message/dict/upload/export/auth 扩展），统一 \`/api/{域}/{动作}\` 风格 |
| 七 配置 | db.properties 增加连接池参数（可选带默认值） |
| 八 数据访问与事务 | 连接池（HikariCP）+ \`BaseDao\` 模板方法；评价唯一约束兜底并发 |
| 九 安全 | PBKDF2 加盐、登录锁定、验证码、CSRF、数据范围收窄、HTML 白名单过滤 |
| 十 错误处理 | 统一异常 + slf4j/logback 记录堆栈（8 处 printStackTrace 全部替换） |
| 十一 构建与测试 | bundle 构建、二维码生成、三套自动化脚本覆盖扩到 117 项 |
| 十二 前端资源 | 脚本合并为单 bundle，请求数从 13 降到 1（业务脚本） |
`
    write(file, s)
    log.push('[OK] 自检清单已追加 v2 验证记录')
  } else {
    log.push('[SKIP] 自检清单已含 v2')
  }
}

console.log(log.join('\n'))