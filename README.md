# 湖畔林语后勤管理平台

住宅小区后勤维修管理 Web 系统：**业主线上报修 → 后勤管理员接单派单 → 维修人员上门维修 → 自动留档 → 业主评价**，并扩展仓库/库存、突发情况优先级、后台排班、看板统计。

Java Web 课程设计项目，采用 **B/S 架构 + Servlet + JSP + JDBC + MySQL**，Filter 统一鉴权，前端 **Bootstrap + jQuery(Ajax) + ECharts**，密码 MD5 摘要存储，Session 登录态，工单状态由数据库状态字段（状态机）控制。

---

## 一、技术栈

| 层次 | 技术 | 版本 |
| --- | --- | --- |
| 后端语言 | Java（Jakarta Servlet 6.1 / JSP 4.0） | JDK 17+（本机验证 JDK 25，编译 `--release 17`） |
| Web 容器 | Apache Tomcat | 11.x（Jakarta EE 11；10.1+ 亦可） |
| 数据库 | MySQL | 8.0+（本机验证 26.7） |
| JDBC 驱动 | mysql-connector-j | 8.3.0 |
| JSON | Gson | 2.10.1 |
| 视图 | JSP（Jakarta 命名空间） | JSP 4.0 |
| 前端 | Bootstrap 5 + jQuery 3 + ECharts 5 + Bootstrap Icons 1.13 | 本地化于 `webapp/assets/vendor/` |
| 构建 | Maven（pom.xml）或附带的 Node 包装脚本（无 Maven 环境） | — |

> **命名空间说明**：Tomcat 10 起 Servlet API 从 `javax.*` 迁移到 `jakarta.*`。本项目已按 Jakarta 编译，
> 仅支持 **Tomcat 10.1 / 11**；不能在 Tomcat 9 上运行（Tomcat 9 会因找不到 `javax.servlet` 类导致过滤器启动失败）。

---

## 二、运行前置条件

1. **JDK 17 及以上**（`java -version` 可执行；Tomcat 11 要求 Java 17+）
2. **MySQL 8.0 及以上**，服务已启动，拥有建库与写表权限
3. **Tomcat 10.1 或 11**（Jakarta EE，`jakarta.*` 命名空间；本项目按 Jakarta EE 11 编译，**不支持 Tomcat 9**）
4. 可选：Maven 3.6+（若使用附带的 Node 构建脚本则无需 Maven）
5. 可选：Node.js 18+（仅用于辅助构建脚本，不影响运行）

---

## 三、启动步骤

### 1. 建库并导入初始数据

```bash
mysql -u root -p < sql/schema.sql      # 建库 + 11 张表（8 张业务表 + 3 张支撑表）
mysql -u root -p hupan_linyu < sql/data.sql   # 导入演示数据（可重复执行，会先清空）
```

### 2. 配置数据库连接

编辑 `src/main/resources/db.properties`（本地初始化时从 `db.properties.example` 复制）：

```properties
db.driver=com.mysql.cj.jdbc.Driver
db.url=jdbc:mysql://localhost:3306/hupan_linyu?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
db.username=root
db.password=你的数据库密码
```

> `db.properties` 含口令，已列入 `.gitignore` 不入库；仓库内仅保留占位模板 `db.properties.example`。
> `characterEncoding` 必须写 Java 编码名 `UTF-8`（不能写 MySQL 字符集名 `utf8mb4`，否则驱动抛 `Unsupported character encoding`）。

### 3. 构建

**方式 A：Maven**
```bash
mvn clean package        # 产物 target/hupan-linyu.war
```

**方式 B：附带的 Node 包装脚本（无 Maven 时）**
```bash
node scripts/build.mjs   # = 下载依赖 + javac 编译 + 打包 WAR
```

### 4. 部署与访问

```bash
# 将 WAR 复制到 Tomcat webapps 目录
cp target/hupan-linyu.war $CATALINA_HOME/webapps/

# 启动 Tomcat（Windows）
%CATALINA_HOME%\bin\startup.bat
# 或前台运行（便于看日志）
%CATALINA_HOME%\bin\catalina.bat run
```

访问地址：**http://localhost:8080/hupan-linyu/**

> 端口以 `conf/server.xml` 的 `<Connector port="...">` 为准；上下文路径默认为 WAR 文件名 `hupan-linyu`。
> 若用 IDEA 部署（Artifact: `hupan-linyu:war`），上下文路径可能为 `/hupan_linyu_war`，以 IDEA Run 配置中的
> 「Application context」为准；前端已做上下文感知，路径变化无需改代码。

**部署排错**：若启动时报
`严重 ... 一个或多个筛选器启动失败` / `Context [...] 启动失败`，
通常是容器与编译命名空间不一致 —— 本工程按 **Jakarta**（`jakarta.servlet`）编译，须运行在 **Tomcat 10.1+ / 11**；
在 Tomcat 9 上会因找不到 `javax.servlet.Filter` 而失败。

---

## 四、初始账号与初始数据

演示账号密码统一为 **123456**（数据库中存 MD5 摘要，非明文）：

| 角色 | 用户名 | 密码 | 登录后落地页 |
| --- | --- | --- | --- |
| 系统管理员 | `admin` | 123456 | 系统管理 `/admin/users.html` |
| 后勤管理员 | `hqadmin` | 123456 | 报修工单 `/admin/orders.html` |
| 维修人员 | `worker1` / `worker2` / `worker3` | 123456 | 我的任务 `/worker/tasks.html` |
| 业主 | `owner1` / `owner2` / `owner3` / `owner4` | 123456 | 我的报修 `/owner/my-repairs.html` |

初始数据（`sql/data.sql`）：

- **9 个账号**、3 名维修人员档案、4 名业主档案（楼栋 B1~B4）
- **9 张工单**：覆盖 待处理/处理中/已完成 三态，含 1 张特急（电梯故障）、2 张紧急、1 张草稿
- **4 份维修留档**、**4 条评价**（含 1 条 2 星低分用于演示回访整改）
- **12 种仓库物资**（其中 2 种低于预警阈值）、7 条出入库流水
- **24 条排班**（未来 8 天 × 早/晚/夜三班，含调班与临时加派样例）
- **3 条公告**、3 个突发情况优先级等级（特急 1h / 紧急 4h / 一般 24h）

---

## 五、配置修改指引

| 需要修改的内容 | 位置 |
| --- | --- |
| 数据库地址 / 账号 / 口令 | `src/main/resources/db.properties` |
| 建表结构与索引 | `sql/schema.sql` |
| 演示数据 | `sql/data.sql`（可重复执行，会先清空表） |
| Tomcat 端口 | `%CATALINA_HOME%/conf/server.xml` |
| 登录白名单（无需登录即可访问的页面与接口） | `com.hupanlinyu.filter.AuthFilter` 的 `PUBLIC_PREFIX` / `PUBLIC_API` |
| 页面级角色规则（目录 → 允许角色） | `com.hupanlinyu.filter.AuthFilter` 的 `PAGE_ROLES` |
| 密码算法 | `com.hupanlinyu.util.MD5Util`（唯一摘要入口，可替换为 BCrypt） |
| 响应结构 | `com.hupanlinyu.util.Result`（`code/msg/data`） |
| 库存预警阈值 | 表 `warehouse_item.threshold`（页面上亦可编辑） |
| 紧急工单响应时限 | 表 `urgent_level.response_hours`（页面“优先级管理”可编辑） |

---

## 六、功能模块

| 模块 | 说明 | 主要页面 |
| --- | --- | --- |
| 登录注册 | 4 类角色登录、业主自助注册、Session 登录态、账号启停 | `login.html`、`register.html` |
| 报修工单 | 提交/草稿、接单、派单、开始处理、完成维修；状态机 0→1→2；操作日志留痕 | `admin/orders.html`、`owner/my-repairs.html`、`worker/tasks.html` |
| 仓库管理 | 物资档案 CRUD、进货入库、领用出库（关联工单号） | `admin/warehouse.html` |
| 库存管理 | 库存预警、入库/出库/盘点、出入库流水 | `admin/inventory.html` |
| 维修留档 | 完成维修自动归档；按楼栋/时间/工单号/关键字检索 | `admin/archive.html` |
| 优先级管理 | 特急/紧急/一般等级配置（响应时限可编辑）、超时自动升级提醒 | `admin/priority.html` |
| 业主评价 | 星级+文字；平均分/满意度/星级分布；低分（≤2 星）回访整改 | `admin/evaluations.html` |
| 后台排班 | 早/晚/夜三班**月历视图**、新增、调班互换、临时加派、当班查询 | `admin/schedule.html`、`worker/my-schedule.html` |
| 看板统计 | 各楼栋报修数、7 日趋势、状态分布、评价分布、人员排行、紧急工单、低库存 | `admin/dashboard.html` |
| 系统管理 | 用户/角色管理、重置密码、启停用、楼栋基础数据、公告维护 | `admin/users.html` |

---

## 七、项目结构

```
hupan-linyu/
├── pom.xml                          Maven 构建与依赖声明
├── sql/
│   ├── schema.sql                   建库与 11 张表（8 业务表 + 3 支撑表）
│   └── data.sql                     演示数据（可重复执行）
├── scripts/                         辅助构建脚本（无 Maven 环境时使用）
│   ├── build.mjs                    一键构建：依赖 + 编译 + WAR
│   ├── fetch-libs.mjs               下载编译/运行所需 jar 到 lib/
│   ├── compile.mjs                  javac 编译源码到 out/classes
│   ├── build-war.mjs                组装 webapp 并打包 WAR
│   ├── fetch-tomcat.mjs             下载 Tomcat 11（本地验证用）
│   ├── reset-db.mjs                 重置演示数据
│   ├── adapt-api.mjs                前端 API 层注册后端路由（构建辅助）
│   ├── e2e-test.mjs                 接口级端到端冒烟（46 项）
│   ├── page-smoke.mjs               页面级渲染冒烟（16 页，真实后端）
│   └── button-smoke.mjs             按钮交互冒烟（41 项：弹窗/下拉/提交/覆盖层）
├── src/main/
│   ├── java/com/hupanlinyu/
│   │   ├── filter/                  请求入口前置：编码过滤器、鉴权过滤器
│   │   ├── controller/              请求入口层：10 个 Servlet + BaseServlet
│   │   ├── service/                 业务层：业务规则与事务边界
│   │   ├── dao/                     数据访问层：预编译 SQL / 事务内行锁
│   │   ├── model/                   模型层：纯数据对象（11 个实体）
│   │   └── util/                    基础设施：连接与事务管理、MD5、JSON、统一响应
│   ├── resources/
│   │   ├── db.properties.example    数据库配置模板（占位值）
│   │   └── db.properties            本地实际配置（不入库）
│   └── webapp/
│       ├── index.html / guide.html / login.html / register.html / 403.html / 404.html
│       ├── admin/                   后勤与系统管理员 9 个页面
│       ├── worker/                  维修人员 2 个页面
│       ├── owner/                   业主 1 个页面
│       ├── assets/{css,js,images}/  业务前端资源（脚本按域拆分，含门户公开接口 public.js）
│       ├── assets/vendor/           第三方库（Bootstrap/jQuery/ECharts/Icons，含来源版本）
│       └── WEB-INF/
│           ├── web.xml              部署描述符（Filter 注册、欢迎页、错误页）
│           └── views/               JSP 错误页（403.jsp / error.jsp）
└── docs/                            设计与接口文档
    ├── 接口清单.md                  11 组接口的方法/参数/权限/响应
    ├── 数据库设计.md                11 张表结构、索引、字段映射、业务约束
    ├── 页面清单对照表.md            概要功能点 → 页面 → 路径 → 状态
    ├── 项目规范自检清单.md          十四维度规范自检与验证记录
    ├── 业务逻辑答辩手册.md          按业务流程顺序的 46 个问答（答辩用）
    └── 功能实现详解手册.md          逐功能的四层实现链路（页面→接口→业务→SQL）
```

---

## 八、验证

```bash
# 1. 接口级端到端冒烟（需 MySQL 已导入数据 + Tomcat 已部署运行）
node scripts/e2e-test.mjs

# 2. 页面级渲染冒烟（jsdom 真实加载页面，经 XHR 调后端并断言渲染结果）
node scripts/page-smoke.mjs

# 3. 按钮交互冒烟（逐个点击编辑/派单/入库/盘点/调班/公告/完成维修等按钮，断言弹窗与下拉）
node scripts/button-smoke.mjs

# 4. 重置演示数据（测试会改变数据，重测前执行）
node scripts/reset-db.mjs
```

**最近一次验证结果**（Tomcat 11.0.27 + JDK 25 + MySQL 26.7）

| 验证项 | 结果 |
| --- | --- |
| Java 编译（Jakarta API，`--release 17`） | 51 个源文件编译通过，字节码 major 61 |
| 接口端到端（`e2e-test.mjs`） | **46 项通过 / 0 失败** |
| 页面渲染（`page-smoke.mjs`） | **16 页通过 / 0 失败** |
| 按钮交互（`button-smoke.mjs`） | **41 项通过 / 0 失败** |
| 自定义上下文 `/hupan_linyu_war`（模拟 IDEA Artifact 部署） | 接口 46/46、页面 16/16，上下文自适应生效 |
| 页面可访问性 | 18 个页面 HTTP 200 |
| 未登录访问后台页 | 302 → `/login.html` |
| 越权访问（业主/维修工访问 `admin/`） | 302 → `/403.html` |

接口端到端测试覆盖：未登录 401、四类角色登录、错误密码、接口级 403 授权、页面级角色跳转、
工单状态机全流程（接单→防重复接单→派单→防重复派单→未开始不可完成→开始→完成）、
完成维修自动留档 + 领用扣库存 + 流水关联工单号、重复完成拒绝、评价提交/重复/越界校验、
看板统计、留档检索、排班与当班、优先级预警与等级配置、用户列表（不下发密码）、库存预警、登出失效。

---

## 九、开发约定

- **分层调用单向**：`controller → service → dao`，禁止反向依赖；controller 不写 SQL，dao 不含业务规则。
- **事务边界在 service**：`DBUtil.beginTx() → 业务操作 → commitTx()/rollbackTx()`，异常路径必回滚；
  领用出库使用 `SELECT ... FOR UPDATE` 行锁防并发超卖。
- **SQL 全部预编译**（`PreparedStatement`），用户输入不拼接。
- **鉴权集中**：`AuthFilter` 白名单 + 登录态键 `Session["user"]` + 角色校验；前端 `guard.js` 仅作体验层。
- **统一响应**：`{code, msg, data}`，`code=0` 成功；业务异常 `BizException` 由 `BaseServlet` 统一转换，堆栈只入日志。
- **命名**：包全小写；类大驼峰；方法与变量小驼峰；常量全大写下划线；数据库表列 snake_case，代码字段小驼峰（映射规则见各 model 类注释）。
- **前端接口层**：`webapp/assets/js/api/http.js` 提供 `USE_MOCK` 开关与 `apiFn/apiGet` 接口工厂；
  本工程部署在 Tomcat 时 `USE_MOCK=false`，页面直接调用 Servlet。
- **上下文感知路径**：`utils.js` 由脚本自身 URL 推导 Web 上下文前缀（`HL.CTX`），
  `HL.rel()` 生成带上下文前缀的跳转路径，接口请求由 `API_BASE + '/api/...'` 拼接，
  因此上下文名（WAR 文件名）或端口变化不会产生 404。

---

## v2 能力升级（本次迭代）

> 数据库升级：在已有库上执行 `sql/upgrade_v2.sql`（一次）；全新安装直接执行 `sql/schema.sql`（已含 v2 结构）。

### 新增功能

| 能力 | 说明 | 主要接口 |
| --- | --- | --- |
| 草稿编辑/提交闭环 | 草稿可反复编辑、确认后转正式工单 | `/api/order/updateDraft`、`/api/order/submitDraft` |
| 工单取消 | 业主/后勤可取消，记录原因与操作人，看板单列统计 | `/api/order/cancel` |
| 工单转派 | 处理中工单改派他人，通知新旧维修人员 | `/api/order/reassign` |
| 派单推荐 | 按工种匹配 + 在手工单数排序推荐 | `/api/order/workers` |
| 站内消息中心 | 派单/完工/低分/转派事件通知，顶栏铃铛未读；**点击消息跳转到对应页面并自动打开详情**（`?orderId=` / `?evaluationId=`） | `/api/message/*` |
| 附件真实上传 | 图片/PDF/Word 落盘，白名单与 10MB 限制，随工单/留档/公告归档 | `/api/upload` |
| 数据导出 | 工单/留档/流水/评价导出 CSV（Excel 直接打开） | `/api/order/export`、`/api/export/*`、`/api/evaluation/export` |
| 评价申诉 | 维修人员对低分评价申诉，后勤受理/驳回 | `/api/evaluation/appeal*` |
| 回访整改记录 | 一条评价可多次回访，形成整改闭环 | `/api/evaluation/followupAdd`、`/api/evaluation/followups` |
| 维修人员绩效 | 完成量/平均工时/及时率/评分/回访统计 | `/api/dashboard/workerReport` |
| 数据字典 | 故障类型/楼栋入库，系统管理员可维护 | `/api/dict/*`、`/api/public/dict` |
| 多小区维度 | 业务数据按小区隔离，系统管理员可切换 | `/api/auth/switch-community` |
| 报修模板/知识库 | 选故障类型自动带出描述模板 | `/api/public/templates` |
| 扫码报修 | 首页二维码 + 楼道张贴入口 | `scripts/gen-qr.mjs` |
| 公告富文本 | 白名单过滤 HTML，支持加粗/斜体/列表/附件链接 | `/api/user/noticeCreate` |

### 工程与安全优化

| 项 | 变化 |
| --- | --- |
| 连接池 | `DBUtil` 改用 HikariCP（参数可在 db.properties 覆盖，默认 maxPool=10） |
| 密码算法 | MD5 → PBKDF2-HmacSHA256（加盐 12 万次迭代），旧 MD5 登录时自动升级 |
| 登录防爆破 | 连续失败 5 次锁定 10 分钟，登录需数学题验证码 |
| CSRF | 双提交 Cookie（登录下发 `HL_CSRF`，写请求校验 `X-CSRF-Token`） |
| 数据范围 | 维修人员只能看自己的工单、业主只能看自己的工单（后端收窄） |
| 日志 | `printStackTrace` → slf4j + logback（控制台 + 按天滚动文件） |
| 工单列表 | 服务端分页（page/pageSize），前端保持筛选与复合排序 |
| N+1 查询 | 列表批量装配留档/评价（一次 IN 查询） |
| 索引 | 新增 `idx_order_draft_priority`、`idx_flow_type_time`、评价 `uk_eval_order` 唯一约束 |
| 及时率口径 | 改为关联 `urgent_level.response_hours`，与优先级配置一致 |
| 前端脚本 | 12+ 个脚本合并为 `assets/js/app.bundle.js`（构建期生成，请求数下降） |
| 搜索防抖 | 6 个列表页搜索框统一 300ms 防抖 |
| 控制器参数 | 各 Servlet 私有参数解析统一收敛到 `BaseServlet` |
| 常量 | 新增 `util/Constants`（状态/优先级/角色/消息类型），替代魔法数字 |

### 新增构建/验证命令

```bash
node scripts/fetch-libs.mjs && node scripts/fetch-extra-libs.mjs   # 下载 lib 依赖（或 pnpm update:vendor）
node scripts/build-bundle.mjs   # 生成 assets/js/app.bundle.js
node scripts/gen-qr.mjs         # 生成扫码报修二维码（可用 HL_PUBLIC_URL 指定公网地址）
node scripts/e2e-test.mjs       # 接口端到端（60 项）
node scripts/page-smoke.mjs     # 页面渲染（16 页）
node scripts/button-smoke.mjs   # 按钮交互（41 项）
node scripts/test-message-route.mjs  # 消息跳转（7 项）
```

> 修改 `assets/js/**` 下任何源文件后，需要重新执行 `build-bundle.mjs` 再打包，否则页面加载的是旧 bundle。


---

## v3 能力升级（接线调度与自动派单）

### 新增角色：接线员（dispatcher）

| 项 | 说明 |
| --- | --- |
| 职责 | 接听业主电话，按业主口述代报工单；可自动派单、查看本小区工单 |
| 落地页 | `dispatcher/workbench.html`（接线工单工作台） |
| 演示账号 | `callcenter / 123456`（小林·接线员） |
| 权限 | 可代报、可自动派单、可查工单；**不可**进入系统管理/仓库/排班等后台功能 |

### 自动接单 + 自动派单

- 触发方式：
  1. 接线员代报时勾选「提交后自动接单并派单」（默认勾选）；
  2. 业主报修时可勾选「提交后自动派单」；
  3. 后勤工单页：单条「自动派单」按钮 / 「一键自动派单」（全部待处理）。
- 选人策略（`OrderService.chooseWorker`）：
  **工种匹配优先 → 今日当班优先 → 在手工单最少 → 技能等级高 → 工号小**
- 事务与留痕：同一事务内完成「自动接单 → 派单」，写入两条操作日志（自动接单/自动派单，含策略说明），并向维修人员发送站内消息。
- 接口：`/api/order/dispatcherSubmit`、`/api/order/autoDispatch`、`/api/order/autoDispatchAll`、`/api/order/owners`

### 演示数据扩充

| 项 | v2 | v3 |
| --- | --- | --- |
| 楼栋 | 6 栋（B1–B6） | **8 栋（B1–B8）** |
| 业主 | 4 户 | **12 户**（owner1–owner12） |
| 维修人员 | 3 名 | **8 名**（worker1–worker8，含水电/家电/电梯/木工/综合） |
| 工单 | 9 张 | **21 张**（含 8 张待处理，供自动派单演示） |
| 排班 | 24 条 | **32 条**（新增人员已排班，供"当班优先"策略） |
| 账号总数 | 9 | **23**（含接线员 1 名） |

> 演示账号：`callcenter`（接线员）、`worker4`–`worker8`（新维修人员）、`owner5`–`owner12`（新业主），密码均为 `123456`。
> 数据升级：重新执行 `node scripts/reset-db.mjs` 或手动导入 `sql/data.sql`；**无需改表结构**。


---

## v4 能力升级（自动排班与合理分配）

### 一键自动排班

后台「排班管理」新增 <b>自动排班</b> 按钮：选择日期范围（默认今天起 7 天）、参与班次（早/晚/夜）、是否保留已有排班，点击即按规则自动生成排班，并给出**预览表**与**每人班次数**统计。

界面入口：`admin/schedule.html` → 工具栏「自动排班」；接口：`POST /api/schedule/auto`。

### 分配规则（合理分配）

| 规则 | 说明 |
| --- | --- |
| 班次全覆盖 | 每天每个选中班次至少安排 1 人；人手不足时标记「未覆盖」而不是硬排 |
| 一人一天一班 | 同一维修人员同一天只排 1 个班次 |
| 夜班次日休息 | 前一天上夜班的人员，次日不再安排任何班次（避免夜班接早班） |
| 公平轮换 | 优先安排**总班次最少**的人；并列时选**该班次次数最少**的人 |
| 保留 / 重排 | 默认「保留已有排班，只补空缺」；关闭则先清空该日期范围再重新分配 |
| 事务与留痕 | 生成在单事务内完成（失败整体回滚），每条记录备注「自动排班」并写入排班明细 |

### 算法要点（`ScheduleService.autoArrange`）

1. 读取本小区维修人员与范围内已有排班；
2. 按日期递增、班次按「早→晚→夜」顺序逐格填充；
3. 每格排除：当天已排班者、前一晚夜班者；
4. 候选按 (总班次, 该班次次数, 工号) 升序取第一人；
5. 范围上限 31 天，返回 `{created, skipped, uncovered, days, shifts, workers, preview}`。

> 演示：用 `hqadmin / 123456` 登录 → 后台排班 → 自动排班 → 开始自动排班（默认保留模式），可看到 7 天 × 3 班的分配结果与每人班次统计。


---

## v5 能力升级（完整后勤管理平台 · 35 栋 · 小区平面图）

### 规模与数据

| 项 | v4 | v5 |
| --- | --- | --- |
| 楼栋 | 8 栋 | **35 栋（B1–B35，A/B/C 三区）** |
| 业主 | 12 户 | **60 户**（覆盖全部 35 栋） |
| 维修人员 | 8 名 | **12 名** |
| 工单 | 21 张 | **80 张**（待处理 / 处理中 / 已完成 / 已取消） |
| 工作人员 | 只含维修 | **19 名**：维修 12 + 保安 3 + 绿化 2 + 设备 2（另有证书 31 张） |
| 角色 | 5 类 | **8 类**：新增 保安 security / 绿化养护员 greening / 设备管理员 equipment |

> 演示账号（密码均 123456）：`security1`（保安·赵铁柱）、`gardener1`（绿化·李园）、`equipment1`（设备·吴国庆）；登录页「演示账号」可一键填充 8 类角色。
> 数据升级：`node scripts/init-db.mjs`（重建结构 + 数据）或 `node scripts/reset-db.mjs`（仅重置数据）；已有库增量：执行 `sql/upgrade_v5.sql` 后再导入数据。

### 首页小区平面图（数据驱动 SVG）

- 首页新增「小区平面导览」：35 栋楼 + 道路 + 公共设施（北门/南门/地下车库入口/配电房/消防泵房/中心花园/物业服务中心）+ 草坪绿化。
- 悬停楼栋提亮并显示**楼号 / 分区 / 单元数 / 楼层 / 户数**；点击弹出信息卡：责任维修人员、累计报修 / 待处理数、快捷入口「进入工作台 / 我要报修」「查看公告」。
- 图例可切换图层：楼栋 / 公共设施 / 消防通道 / 停车区域；右上角可放大 / 缩小 / 复位。
- 坐标来自 `DICT.buildings`（x/y/w/h/zone），**新增楼栋无需改绘图代码**；楼栋报修统计与责任维修人员来自 `GET /api/public/map`。
- 平面图渲染逻辑：`assets/js/site-map.js`（`HL.SiteMap.render`）。

### 现场照片（含历史已完成工单）

- **业主提交报修** / **接线员代报**：至少 1 张故障现场照片（前端校验 + 后端校验，草稿可不传但提交草稿时需有照片）。
- **维修完成**：至少 1 张完工现场照片（`fileIds` 必传），自动写入留档 `repair_archive.photos`；无照片被拒。
- **历史 80 张工单全部补齐现场照片**（本地 SVG 插画，`assets/images/photos/`，不依赖外网）；34 份留档含完工照片。
- 照片墙支持点击放大（全屏 Lightbox，Esc/点击遮罩关闭）；工单/留档列表显示缩略图与张数。

### 派单在岗提示

- 派单弹窗列出 12 名维修人员卡片：姓名、工种、技能等级、**状态徽章（当班 / 当班·在工已满 / 休息）**、在工单数、今日班次时段、最早就绪时间、证书（到期状态）。
- 右侧展示所选人员的 **近 7 天排班条**（按班次着色）、持证情况、下一班次，并可跳转完整档案 / 排班表。
- 选中「休息」或「在工 ≥3 单」人员时出现红色警告，点击确认派单需**二次确认**（允许强制派单）。
- `GET /api/order/workers` 新增字段：`onDuty, shift, shiftLabel, shiftTime, available, state, stateLabel, overloaded, earliestReady, nextShift, weekSchedule, certs, staffNo, hireDate`。

### 排班月历

- 后台排班页采用 **月历视图**：按天显示当班人员（早班青 / 晚班橙 / 夜班灰），点击日期展开**当日三班明细**，可直接调班 / 删除 / 在该日新增排班。
- 自动排班、调班、临时加派、新增/删除后月历与下方排班明细联动刷新；派单弹窗内嵌近 7 天迷你排班条。

### 工作人员档案（全岗位）

- `admin/staff.html`：人员列表（岗位筛选 + 关键字）、统计卡、证书到期提醒条；「查看档案」展示基础信息、工种/职务、技能等级、联系电话、入职日期、证件号后四位（脱敏）、紧急联系人、证书（30 天内到期标黄、已过期标红）、近 7 天排班、在工/完成量/评分等统计。
- 档案范围：维修人员（worker）+ 保安 / 绿化 / 设备（staff 表）；证书 `staff_certificate`（31 张种子，含临期/过期样例）。
- 支持新增/删除证书；维修人员仅可查看**本人**档案（`/api/staff/me` / detail 越权 403）；派单弹窗「查看完整档案」、排班人员行、系统管理用户列表均可跳转。
- 接口：`/api/staff/{list|detail|me|overview|certs/expiring|cert/save|cert/delete}`。

### 新业务域（完整后勤管理平台）

| 业务域 | 数据表 | 页面 | 核心能力 |
| --- | --- | --- | --- |
| 设备设施 | equipment / inspection_plan / inspection_record / maintenance_order | admin/equipment.html、admin/inspection.html、admin/maintenance.html、worker/inspection.html | 24 台设备（水/电/电梯/消防/其他）台账；14 项巡检计划（日/周/月）；巡检打卡顺延下次日期，异常自动生成维保工单并通知责任人；设备一键转维保单；到期提醒 |
| 消防安全 | fire_facility / fire_check / elevator_check | admin/fire.html | 16 处消防设施（灭火器/消火栓/喷淋/烟感/应急照明）临期/过期标红；检查登记；8 部电梯年检/维保到期提醒 |
| 保安管理 | security_shift / patrol_point / patrol_record / visitor / security_event | admin/security.html、security/workbench.html | 保安排班（7 天周表）、8 个巡逻点、巡逻打卡（异常标红）、访客登记/离开/婉拒、事件上报/处置；门岗工作台一站式操作 |
| 车辆出入 | parking_space / vehicle / vehicle_access_log | admin/vehicles.html、security/workbench.html | 36 个车位、22 辆车（月租/临停/访客/黑名单）、出入记录；**月租有效自动放行、过期按临停 10 元、黑名单禁止放行、访客登记放行** |
| 绿化养护 | greening_area / greening_task / greening_record | admin/greening.html、gardener/tasks.html | 8 处绿地 4700㎡ 台账；10 项养护任务（修剪/施肥/浇水/病虫害/补种，超期标红）；开始执行/完成打卡（含照片） |
| 业主档案 | owner（扩展）+ owner_member / owner_pet / owner_change_log | admin/owners.html、owner/profile.html | 60 户档案、35 栋筛选、分页；家庭成员/宠物/名下车辆；编辑逐字段写变更日志；业主自助查看与修改联系方式（仅 phone/emergencyContact） |
| 看板扩展 | `/api/dashboard/platform` | admin/dashboard.html | 设备完好率、巡检完成率、消防正常率、电梯年检到期、今日访客、今日车辆通行/收费、绿化完成率、证书到期；待办提醒 chips；35 栋横向条形图（可缩放） |

### 工单闭环补强

- 业主在「我的报修」对已完成工单可 **确认验收** 或 **申请返修**（填写理由）→ 生成关联原单的返修工单（`parent_order_id`、待处理、保留原故障照片）；重复验收/返修被拒；非业主 403。
- 工单列表新增：现场照片缩略图+张数、验收状态徽章（待验收 / 已验收 / 返修中）；详情展示验收信息、故障照片墙、完工照片墙。
- 接口：`POST /api/order/ownerAccept`、`POST /api/order/ownerRework`。

### v5 测试基线（真实环境）

| 测试 | 结果 |
| --- | --- |
| `node scripts/e2e-test.mjs` | **164 通过 / 0 失败**（含新增 50 项：业务域 + 照片 + 在岗 + 验收返修 + 人员档案 + 新角色 + 看板） |
| `node scripts/page-smoke.mjs` | **32 / 32 通过**（新增 15 项新页面断言，首页平面图 35 栋） |
| `node scripts/button-smoke.mjs` | **84 / 84 通过**（新增 37 项新模块按钮/弹窗交互） |
| `node tools/browser-modal-smoke.mjs`（Edge 真实渲染） | 16 / 16 通过 |
| `node tools/browser-v5-check.mjs`（Edge 真实渲染） | **25 / 25 通过**（平面图交互 / 照片灯箱 / 派单在岗提示 / 排班月历 / 人员档案） |

### 重新初始化（v5）

```powershell
node scripts/init-db.mjs      # 重建 schema + 导入 v5 数据（35 栋 / 60 业主 / 80 工单 ...）
node scripts/build-bundle.mjs # 合并前端脚本（26 个源文件，含 6 个新 API + site-map）
node scripts/build.mjs        # 编译 + 打包 WAR
# 部署 WAR 到 Tomcat 并重启；浏览器 Ctrl+F5
```

> 已有数据库可执行 `sql/upgrade_v5.sql`（幂等）增量建表/加列，再执行 `node scripts/reset-db.mjs` 导入 v5 数据。
> 新增账号（密码 123456）：`security1/security2/security3`（保安）、`gardener1/gardener2`（绿化）、`equipment1/equipment2`（设备）、`worker9~worker12`（维修）、`owner13~owner60`（业主）。


---

## v6 界面优化（统计栏改版）

- 全局统计组件 `HL.C.statCard` 重构为 **柔光玻璃 KPI 卡**：左侧渐变图标徽章 + 标题 + 大号数值 + 带色点的说明文字，右上角柔光晕染、右下角序号水印（CSS 计数器 01/02/…），悬停上浮 + 图标微旋，进入时轻微上浮淡入。
- 原有 6 种色系保留（青/橙/紫/绿/红/灰），全部映射为「浅色卡片 + 对应色图标/晕染」，与既有青绿品牌色一致；不再使用大面积纯色渐变块。
- 修复 10 个页面（首页、看板、报修工单、业主评价、绿化、业主档案、人员档案、维修任务、我的报修、我的养护）统计卡直接放在 Bootstrap row 里被强制占满整行的问题：通过 `:has(> .stat-card)` 自动转为等宽自适应网格（桌面 3–6 列、移动端 2 列），带列包装的页面保持原布局。
- 字号/间距/换行做移动端适配（`text-wrap: balance`、两行截断）；演示数据完工耗时优化，看板「处理及时率」由 24% 修正为合理值（82%）。
- 截图：`tools/v6-stats-*.png`（dashboard / index / orders / security / vehicles / owners / staff / evaluations / worker-tasks / owner-mine / workbench）。
- 回归：E2E 164/164、页面 32/32、按钮 84/84、浏览器模态框 16/16、浏览器 v5 验收 25/25 全部通过。


---

## v7 界面优化（后台排班移除周视图）

- 后台排班页 `admin/schedule.html` **仅保留月历视图**：页面默认直接展示月历（42 格 + 当日三班明细），不再提供「周视图 / 月历视图」切换按钮与上一周/下一周控件。
- 保留并联动：上一月 / 下一月、点击日期展开三班明细、在该日新增排班、调班、删除、自动排班、临时加派；「查看当日当班」会同步在月历中高亮该日期。
- 同步更新 `scripts/page-smoke.mjs`、`tools/browser-v5-check.mjs` 的排班断言（月历 42 格 + 周视图相关元素不存在）。


---

## v8 功能升级（巡逻人员排班）

### 巡逻排班（后台）

- 入口：**保安管理 → 巡逻排班** 页签（`admin/security.html`，后勤管理员 / 系统管理员可操作）。
- 形式：按周查看 7 天 × 早/晚/夜的巡逻安排；每个格子显示 **巡逻区域徽章（A区 / B区 / C区 / 全区）+ 保安姓名 + 联系电话 + 备注**，今日行高亮。
- 操作：上一周 / 下一周 / 回到本周；**新增巡逻排班**（日期、班次、巡逻保安、巡逻区域、备注）；行内删除；同一保安同一日期同一班次重复安排会被拒（409）。
- 区域划分：**A区**（南门 · 1号楼大厅 · 配电房 · 消防泵房）、**B区**（地下车库入口 · 中心花园）、**C区**（北门 · 东侧围墙）、**全区**（全部巡逻点位）。
- 种子数据：未来 7 天共 **28 条**巡逻排班（每天早班 2 人覆盖 A区/B区、晚班 1 人 C区、夜班 1 人全区），今日保安 赵铁柱 早班 A区、孙立 早班 B区、周保国 晚班 C区 与 夜班 全区。

### 门岗工作台联动（`security/workbench.html`）

- 巡逻打卡面板新增 **「我的巡逻任务」**（本人今日巡逻班次与区域，高亮）与 **「今日巡逻安排」**（当日早/晚/夜巡逻人员与区域）。
- **巡逻点位按本人今日巡逻区域自动筛选**：如赵铁柱 今日 A区 巡逻 → 点位下拉仅显示 A区 4 个点位（南门门岗 / 1号楼大厅 / 配电房 / 消防泵房），并提示「按今日巡逻排班筛选：A区（共 4 个点位）」；若未排班或排「全区」则显示全部 8 个点位。
- 工作台聚合接口 `/api/security/board` 新增 `todayPatrolShifts`、`myPatrolShifts` 字段。

### 数据与接口

- 新表：`patrol_shift`（id, date, shift, staff_id, staff_name, area, phone, note, created_at, community_id；唯一键 date+shift+staff_id）。增量脚本：`sql/upgrade_v6.sql`（幂等），`schema.sql` 已含。
- 新接口（`/api/security/patrol-shift/*`）：
  - `GET list?startDate=&endDate=`（默认未来 7 天）— security / logistics / sysadmin
  - `POST save {id?, date, shift, staffId, area, note}` — logistics / sysadmin
  - `POST delete {id}` — logistics / sysadmin
- `/api/security/overview` 新增 `todayPatrolShifts`。

### v8 测试

| 测试 | 结果 |
| --- | --- |
| E2E（新增 13 项：默认 7 天 28 条 / 今日 4 条 / 早班覆盖 A·B区 / board 聚合 / 新增 / 重复 409 / 非法区域 / 越权 403 / 删除） | **177 / 177** |
| 页面渲染（保安管理加巡逻排班入口、工作台加巡逻安排断言） | **32 / 32** |
| 按钮交互（新增 2 项：巡逻排班页签 7 天安排、新增弹窗） | **86 / 86** |
| 真实浏览器 v5 验收（新增 5 项：页签渲染 / 弹窗 / 工作台任务 / 点位筛选 / 无 JS 错误） | **33 / 33** |
| 浏览器模态框 | 16 / 16 |

> 数据升级：`node scripts/init-db.mjs`（重建结构+数据）或已有库执行 `sql/upgrade_v6.sql` 后 `node scripts/reset-db.mjs`。截图：`tools/v8-patrol-shifts.png`、`tools/v8-workbench-patrol.png`、`tools/v8-workbench-patrol-panel.png`。

---

## v9 功能升级（小区综合治理 · 从报修后勤到社区治理）

在 v8 后勤平台（35 栋 / 60 户业主 / 80 张工单）基础上，以「管理整个小区」的视角新增 **小区总览 / 楼栋档案、物业收费、装修备案、业主议事投票** 4 个治理业务域、7 个页面；数据库 42 → **49 张表**，Java 源文件 100 → **111 个**，新增 4 组 24 个接口。

### 新增模块与页面

| 模块 | 入口 / 页面 | 能力 |
| --- | --- | --- |
| 小区总览 / 楼栋档案 | 运营总览 → `admin/community.html` | 12 张 KPI（楼栋 35 / 规划 3792 户 / 业主 60 户 / 车辆 22 / 员工 19 / 收费率 68% / 工单及时率 / 满意度 / 设备完好率 / 消防正常率 / 巡检完成率 / 投票参与率 92%）+ 8 个治理待办直达 + **35 栋楼栋卡片**（A区 12 / B区 12 / C区 11、搜索、排序）+ 楼栋详情弹窗（业主、近期工单、设备、消防、电梯、巡检） |
| 物业收费 | 社区治理 → `admin/billing.html` | 6 张统计卡（本期应收、累计已收、欠费、逾期、收缴率、账单数）；账期 / 费用类型 / 楼栋 / 状态 / 关键字筛选 + 分页；新增账单、按面积自动生成整期物业费、前台收款、勾选批量催缴（站内消息）、费用构成 |
| 我的账单 | 我的社区 → `owner/billing.html` | 本人账单 4 张统计卡 + 收费标准 + 状态页签；未缴 / 逾期账单选微信 / 支付宝 / 银行卡缴费（仅本人，已缴 409） |
| 装修备案 | 社区治理 → `admin/renovation.html` | 6 张统计卡、状态 / 楼栋 / 关键字筛选；新增备案（选业主自动带电话）、通过 / 驳回（驳回说明必填）、完工验收、删除；逾期红标 |
| 我的装修 | 我的社区 → `owner/renovation.html` | 业主身份卡 + 6 张本人统计卡 + 备案卡片（审核 / 验收说明）；提交装修备案弹窗 |
| 业主议事 | 社区治理 → `admin/votes.html` | 4 张统计卡；议题卡片 + 各选项票数 / 百分比进度条；发起议题（动态选项）、结束投票、删除；状态 / 关键字筛选 |
| 业主投票 | 我的社区 → `owner/votes.html` | 4 个议题卡片：进行中未投 → 单选提交（一人一票，重复 409）；已投 / 已结束 → 结果条高亮“我的选择”；未开始 → 温馨提示 |

菜单新增 `社区治理`（物业收费 / 装修备案 / 业主议事）与 `我的社区`（我的账单 / 我的装修 / 业主投票）两个分组，`小区总览` 位于运营总览首项。

### 数据规模（v9 种子）

- 新表 7 张：`building` **35 栋**（3792 户、93 单元、714 层）、`fee_standard` 5 条、`fee_bill` **223 张**（应收 39626.60 元 / 已收 26845.24 元 / 待缴 79 张 / 逾期 17 张 3477.78 元 / 收缴率 68%）、`renovation` **12 条**（3 待审核 / 5 施工中 / 2 已完工 / 2 已驳回，逾期 1 条）、`vote` 4 个议题、`vote_option` 15 个选项、`vote_ballot` **104 票**（参与率 92%）。
- 账期 2026-10 ~ 2026-12；owner1 在议题 1/2 未投票可直接演示投票（议题 3 已投、议题 4 未开始），owner1 名下 4 张账单（3 已缴 / 1 待缴 173.70 元）。
- 维度口径：逾期 = `status=0 AND due_date < CURDATE()`；收费率 = 已收 / 应收 × 100；投票参与率 = 投过票的业主去重数 / 60 × 100；装修逾期 = 施工中且 `end_date < CURDATE()`。
- 增量脚本：`sql/upgrade_v9.sql`（幂等建 7 表）、`sql/v9_data.sql`（v9 种子，已并入 `sql/schema.sql` / `sql/data.sql`）。全新安装 `node scripts/init-db.mjs`；已有库执行 `sql/upgrade_v9.sql` 后导入 `sql/v9_data.sql`。

### v9 测试

| 测试 | 结果 |
| --- | --- |
| Java 编译（`node scripts/compile.mjs`） | **111 个源文件** 通过 |
| E2E（`node scripts/e2e-test.mjs`，新增 66 项 v9 断言） | **243 / 243** |
| 页面渲染（`node scripts/page-smoke.mjs`，新增 7 页） | **39 / 39** |
| 按钮交互（`node scripts/button-smoke.mjs`，新增 27 项） | **113 / 113** |
| 真实浏览器 v9（`node tools/browser-v9-check.mjs`，桌面 + 390px） | **32 / 32** |
| 真实浏览器 v5 回归（`node tools/browser-v5-check.mjs`） | 33 / 33 |
| 浏览器模态框（`node tools/browser-modal-smoke.mjs`） | 16 / 16 |
| 消息跳转（`node scripts/test-message-route.mjs`） | 7 / 7 |

> v9 真实浏览器验收覆盖：小区总览 35 卡 / 12 统计卡 / 楼栋弹窗 / 390px 无横向溢出；物业收费筛选逾期 / 新增账单弹窗 60 户业主；装修备案 12 条 / 审核弹窗；议事 4 议题 / 发起议题弹窗；业主账单缴费弹窗；我的装修空态与 owner3 本人备案；业主投票 4 卡 / 2 个可投议题。截图：`tools/v9-community.png`、`v9-billing-admin.png`、`v9-renovation-admin.png`、`v9-votes-admin.png`、`v9-billing-owner.png`、`v9-renovation-owner.png`、`v9-votes-owner.png`。
> v9 开发约定与模块分工见 `docs/v9-模块开发约定.md`。
