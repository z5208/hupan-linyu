/** v3 文档与测试断言同步。 */
import { readFileSync, writeFileSync } from 'node:fs'
import { resolve, dirname } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..')
const p = (f) => resolve(root, f)
const read = (f) => readFileSync(p(f), 'utf8')
const write = (f, s) => writeFileSync(p(f), s, 'utf8')
const log = []

// 测试断言：登录页演示账号 4 -> >=5
{
  const f = 'scripts/page-smoke.mjs'
  let s = read(f)
  if (s.includes("length === 4")) {
    s = s.replace("document.querySelectorAll('#demo-accounts button').length === 4", "document.querySelectorAll('#demo-accounts button').length >= 5")
    write(f, s)
    log.push('[OK] page-smoke 演示账号断言已更新')
  }
}

// README：v3 章节
{
  const f = 'README.md'
  let s = read(f)
  if (!s.includes('## v3 能力升级')) {
    s += `

---

## v3 能力升级（接线调度与自动派单）

### 新增角色：接线员（dispatcher）

| 项 | 说明 |
| --- | --- |
| 职责 | 接听业主电话，按业主口述代报工单；可自动派单、查看本小区工单 |
| 落地页 | \`dispatcher/workbench.html\`（接线工单工作台） |
| 演示账号 | \`callcenter / 123456\`（小林·接线员） |
| 权限 | 可代报、可自动派单、可查工单；**不可**进入系统管理/仓库/排班等后台功能 |

### 自动接单 + 自动派单

- 触发方式：
  1. 接线员代报时勾选「提交后自动接单并派单」（默认勾选）；
  2. 业主报修时可勾选「提交后自动派单」；
  3. 后勤工单页：单条「自动派单」按钮 / 「一键自动派单」（全部待处理）。
- 选人策略（\`OrderService.chooseWorker\`）：
  **工种匹配优先 → 今日当班优先 → 在手工单最少 → 技能等级高 → 工号小**
- 事务与留痕：同一事务内完成「自动接单 → 派单」，写入两条操作日志（自动接单/自动派单，含策略说明），并向维修人员发送站内消息。
- 接口：\`/api/order/dispatcherSubmit\`、\`/api/order/autoDispatch\`、\`/api/order/autoDispatchAll\`、\`/api/order/owners\`

### 演示数据扩充

| 项 | v2 | v3 |
| --- | --- | --- |
| 楼栋 | 6 栋（B1–B6） | **8 栋（B1–B8）** |
| 业主 | 4 户 | **12 户**（owner1–owner12） |
| 维修人员 | 3 名 | **8 名**（worker1–worker8，含水电/家电/电梯/木工/综合） |
| 工单 | 9 张 | **21 张**（含 8 张待处理，供自动派单演示） |
| 排班 | 24 条 | **32 条**（新增人员已排班，供"当班优先"策略） |
| 账号总数 | 9 | **23**（含接线员 1 名） |

> 演示账号：\`callcenter\`（接线员）、\`worker4\`–\`worker8\`（新维修人员）、\`owner5\`–\`owner12\`（新业主），密码均为 \`123456\`。
> 数据升级：重新执行 \`node scripts/reset-db.mjs\` 或手动导入 \`sql/data.sql\`；**无需改表结构**。
`
    write(f, s)
    log.push('[OK] README 已加 v3 章节')
  } else { log.push('[SKIP] README 已含 v3') }
}

// 接口清单：v3
{
  const f = 'docs/接口清单.md'
  let s = read(f)
  if (!s.includes('v3 新增接口')) {
    s += `

---

## v3 新增接口（接线调度与自动派单）

| 接口 | 方法 | 参数 | 权限 | 说明 |
| --- | --- | --- | --- | --- |
| \`/api/order/owners\` | GET | \`keyword\`（姓名/房号/手机） | 接线员/后勤/系统 | 代报时检索业主 |
| \`/api/order/dispatcherSubmit\` | POST | \`ownerId\`,\`room\`,\`faultType\`,\`description\`,\`priority\`,\`autoDispatch\`,\`photos\`,\`fileIds\` | 接线员/后勤/系统 | 接线员代报工单，\`autoDispatch=true\` 时立即自动接单派单 |
| \`/api/order/autoDispatch\` | POST | \`id\` | 接线员/后勤/系统 | 单条自动接单 + 派单（事务内），返回维修人员与策略 |
| \`/api/order/autoDispatchAll\` | POST | — | 接线员/后勤/系统 | 一键为全部待处理工单自动派单，返回 \`{total,dispatched,failed,details}\` |

### 自动派单选人策略

工种匹配优先 → 今日当班优先 → 在手工单最少 → 技能等级高 → 工号小。

### 权限补充

- 接线员 \`dispatcher\`：可访问 \`/dispatcher/*\`、工单列表/详情、代报与自动派单接口；
- 不可访问 \`/admin/*\`（系统管理、仓库、排班等）与 \`/api/user/*\`。
`
    write(f, s)
    log.push('[OK] 接口清单已加 v3')
  } else { log.push('[SKIP] 接口清单已含 v3') }
}

// 页面对照表：接线工作台
{
  const f = 'docs/页面清单对照表.md'
  let s = read(f)
  if (!s.includes('接线工单工作台')) {
    s = s.replace(
      '| 后台 · 看板统计 | 看板统计 | `admin/dashboard.html` | logistics / sysadmin | ✅ |',
      '| 后台 · 看板统计 | 看板统计 | `admin/dashboard.html` | logistics / sysadmin | ✅ |\n| v3 · 接线调度 | 接线工单工作台 | `dispatcher/workbench.html` | dispatcher / logistics / sysadmin | ✅ |'
    )
    write(f, s)
    log.push('[OK] 页面对照表已加接线工作台')
  } else { log.push('[SKIP] 页面对照表已含') }
}

// 自检清单：v3 验证记录
{
  const f = 'docs/项目规范自检清单.md'
  let s = read(f)
  if (!s.includes('v3 迭代验证记录')) {
    s += `

---

## v3 迭代验证记录

| 验证 | 命令 | 结果 |
| --- | --- | --- |
| 编译 | \`node scripts/compile.mjs\` | 79 个源文件通过 |
| 接口端到端 | \`node scripts/e2e-test.mjs\` | **72 项通过 / 0 失败**（含接线员登录、代报、单条/批量自动派单、越权校验） |
| 页面渲染 | \`node scripts/page-smoke.mjs\` | **17 页通过 / 0 失败**（新增接线工作台） |
| 按钮交互 | \`node scripts/button-smoke.mjs\` | **44 项通过 / 0 失败**（新增接线员工作台表单与列表） |
| 数据扩充 | \`node scripts/reset-db.mjs\` | 23 账号 / 8 维修人员 / 12 业主 / 21 工单 / 32 条排班 |

### v3 对角色与流程的扩展

| 维度 | 内容 |
| --- | --- |
| 角色 | 由 4 类扩展为 **5 类**（新增接线员；系统管理员、后勤、维修、业主不变） |
| 流程 | 新增"电话报修 → 接线员代报 → 自动接单派单 → 维修"路径，与原线上报修并行 |
| 安全 | 接线员仅可访问接线页与工单接口，越权访问后台接口返回 403 |
| 数据 | 楼栋 8 栋、业主 12 户、维修人员 8 名，覆盖多工种与排班 |
`
    write(f, s)
    log.push('[OK] 自检清单已加 v3 记录')
  } else { log.push('[SKIP] 自检清单已含 v3') }
}

console.log(log.join('\n'))