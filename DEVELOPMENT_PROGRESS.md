# 云上东石 V1.0 当前开发进度

## 1. 快照信息

| 项目 | 当前结果 |
|---|---|
| 状态快照时间 | 2026-12-26 16:30（UTC+08:00） |
| 当前分支 | `p4开发` |
| 当前提交 | `3ad6fa7 feat: add leased async task worker and scheduling` |
| 当前开发阶段 | P4 已完成验收，下一阶段 P5 尚未开始 |
| P4 结论 | `DONE`，`TASK-P4-001` 至 `TASK-P4-011` 全部 `DONE` |
| 下一任务 | `TASK-P5-001` |
| 总体生产状态 | 不具备生产上线条件 |

本文件状态以实际代码、Flyway 迁移、测试、Git 和阶段验收文档为依据，不依据聊天中的口头进度判断。

## 2. 阶段进度

| 阶段 | 状态 | 说明 |
|---|---|---|
| P1 技术基线与工程初始化 | `DONE` | 四工程基础、版本兼容、Flyway、安全和 CI 已完成 |
| P2 基础架构、组织、用户、权限和数据库 | `DONE` | 身份、组织、权限、村庄、文件、审计和两端基础壳已完成 |
| P3 电商核心业务 | `DONE` | `TASK-P3-001` 至 `TASK-P3-018` 已验收，外部生产服务仍受 GAP |
| P4 多村运营、财务、佣金及教师虚拟币 | `DONE` | `TASK-P4-001` 至 `TASK-P4-011` 全部验收通过；真实支付和外部生产服务继续受 GAP |
| P5 广汽汽车、积分和文旅业务 | `TODO` | 未开始 |
| P6 独立 Python AI 服务及 AI 能力 | `TODO` | 当前只有健康检查骨架 |
| P7 全量联调、验收和生产准备 | `TODO` | 未开始 |

## 3. P4 已完成任务

| 任务 | 状态 | 实际证据 |
|---|---|---|
| `TASK-P4-001` 教师虚拟币账户与追加账本 | `DONE` | `cloud-dongshi-teacher-wallet`、V23、并发与余额核对测试 |
| `TASK-P4-002` 批量发放、迁移、纠正和异常 | `DONE` | V24、批次/迁移/纠正/异常服务与接口、P4 验收说明 |
| `TASK-P4-003` 佣金规则、计提和退款调整 | `DONE` | `cloud-dongshi-finance`、V25、订单快照和人工确认调整 |
| `TASK-P4-004` 财务事实查询与受权导出 | `DONE` | V26、XLSX 导出、范围交集和审计 |
| `TASK-P4-005` 日对账与月佣金核对 | `DONE` | V27、Sandbox 渠道适配器、差异队列和月核对 |
| `TASK-P4-006` 村级运营与平台监督 | `DONE` | V28、`VILLAGE_MANAGER`、负责人授权门和经营看板 |
| `TASK-P4-007` 组织和村庄负责人界面 | `DONE` | V29、组织与村庄页面、工作台切换和移动端验证 |
| `TASK-P4-008` 通用 Worker 与周期任务 | `DONE` | V30、`cloud-dongshi-task`、租约、重试、支付超时和对账调度 |
| `TASK-P4-009` 财务/虚拟币与运营监督前端 | `DONE` | 四个领域页面、权限门、错误/空状态、XLSX 导出、11 项管理端测试和生产浏览器验收 |
| `TASK-P4-010` 配置与外部准备 | `DONE` | `ConfigCatalog` 白名单、`ConfigBoundaryService`、`GET /api/v1/admin/config-boundaries`、配置边界管理页、OpenAPI `0.30.0`、桌面/移动浏览器验收 |
| `TASK-P4-011` P4 阶段验收 | `DONE` | 21 模块 18 套件 95 项（API 85）全部通过；真实 API、导出、对账重放、负责人范围、配置边界和五路由桌面/移动浏览器验收通过；修复参数错误 500 → 400 |

## 4. 当前正在进行的阶段任务

当前没有登记为 `IN_PROGRESS` 的单项任务。`TASK-P4-011` 已完成，P4 阶段已标记为 `DONE`；下一阶段 P5 尚未开始。

### 4.1 P4-009 已完成内容

- 教师虚拟币：账户与余额核对、账本报表、批量发放预览/确认、账号迁移、人工纠正申请/审批、异常队列。
- 财务：佣金规则与版本、计提查询、退款追加调整人工确认、财务事实查询与受权 XLSX 导出。
- 对账：Sandbox 日对账批次、差异队列人工处理、月佣金事实核对。
- 经营看板：村级运营只读和平台监督只读；平台/村级菜单按权限显示。
- 敏感写操作分别校验 request/confirm、manage/adjust、run/resolve、export 权限；无权限、只读禁用和 Java 403 消息均有页面状态。

### 4.2 P4-010 已完成内容

- 配置写入改为已确认白名单：仅允许 `freight.flat_amount`、`freight.delivery_scope`、`logistics.urge_interval_minutes`，且仅允许 `PLATFORM` 范围；未登记键返回 `400`，未确认命名空间返回 `409`，空值保持为空，不补业务默认值。
- 新增 `GET /api/v1/admin/config-boundaries`（`config:read`），返回 3 项已确认配置、11 项未确认边界和 5 项外部准备状态；未确认项 `executionEnabled=false`、`editable=false`，所有外部准备 `productionEnabled=false`。
- 管理端新增 `/platform/config-boundaries`，按运费、物流、积分、教师虚拟币、支付结算分页展示配置边界与外部准备状态，支持桌面 1440px 和移动 390px 视口。
- 本任务不新增数据库迁移，不关闭任何 GAP，不启用真实支付、对账调度、物流、对象存储或 AI 生产配置。

### 4.3 P4-011 阶段验收

- 后端 21 模块完整 `verify` 成功；18 个套件、95 项测试、0 失败、0 错误、0 跳过，API 85 项通过；MySQL 8.4 V1-V31 迁移和 S3Mock 测试通过。
- 真实 API 验证：Sandbox 日对账同业务日重放返回原批次；财务事实查询与 XLSX 导出（2 工作表、6 行、`VILLAGE:1`）通过；配置边界 14 项/5 项外部准备且生产开关全为 `false`；异步任务 100 条均 `SUCCEEDED`，未见 `DAILY_PAYMENT_RECONCILIATION` 调度任务。
- 村级负责人真实数据范围：临时负责人经营看板返回 `OPERATIONS`，异步任务、财务报表、负责人管理和配置边界返回 403；撤销后看板立即 403；平台管理员看板返回 `SUPERVISION`。
- 发现并修复请求参数缺失/类型错误落入 500 的缺陷：`GlobalExceptionHandler` 统一返回 `400 COMMON_400`，新增 `AdminAuthIntegrationTest` 回归测试；真实 API 复验通过。

### 4.4 下一阶段

- 下一任务：`TASK-P5-001`（广汽品牌、车型、图片、价格来源和搜索；依赖 `TASK-P2-008`，已完成）。
- `TASK-P5-004` 继续受 `GAP-013`，`TASK-P5-006` 继续受 `GAP-017`。
- P5 开发前必须按 `AGENTS.md` 和 `DEVELOPMENT_PLAN.md` 读取对应任务与正式文档，不得把未确认的广汽/积分/文旅规则写成默认需求。

## 5. 未开始任务

- P5：`TASK-P5-001`、`TASK-P5-002`、`TASK-P5-003`、`TASK-P5-005`、`TASK-P5-007` 至 `TASK-P5-012` 为 `TODO`，`TASK-P5-004`、`TASK-P5-006` 为 `BLOCKED`。
- P6：`TASK-P6-001` 至 `TASK-P6-010` 全部 `TODO`。
- P7：`TASK-P7-005`、`TASK-P7-006`、`TASK-P7-007` 为 `BLOCKED`，其余 P7 任务为 `TODO`。

## 6. 阻塞任务

当前没有阻断技术基线开发的 GAP。以下任务受特定边界阻断或限制：

| 任务 | 状态 | 阻断或限制 |
|---|---|---|
| `TASK-P5-004` 积分自动边界 | `BLOCKED` | 自动获取、抵扣、适用车型和上限受 `GAP-013`，只能先建设通用账户和人工配置能力 |
| `TASK-P5-006` 外部采集 | `BLOCKED` | 来源、许可和复核受 `GAP-017`，未登记来源不能执行 |
| `TASK-P7-005` 性能容量 | `BLOCKED` | 性能、容量和阈值目标受 `GAP-019` |
| `TASK-P7-006` 安全隐私 | `BLOCKED` | 隐私保留和脱敏口径受 `GAP-023` |
| `TASK-P7-007` 备份恢复 | `BLOCKED` | RPO/RTO 和保留目标受 `GAP-019` |

`TASK-P7-012` 上线评审仍为 `TODO`；生产阻断 GAP 未关闭或未明确禁用对应功能前不得通过验收。

真实支付、真实 AI、真实物流和其他外部服务当前保持测试或禁用状态，不构成开发阻断，但会阻断生产上线。

## 7. 当前代码状态

### 7.1 Git

- 当前分支：`p4开发`
- 本地 HEAD：`3ad6fa7`
- 远端跟踪：`origin/p4开发`
- 当前分支与远端跟踪分支已同步。
- 暂存区：无修改。
- 用户既有未提交修改：`project.config.json`。
- 当前未提交修改：`TASK-P4-009` 管理端模块、`TASK-P4-010` 配置白名单/边界接口/配置边界页、`TASK-P4-011` 阶段验收文档与参数异常修复、登录与退出缺陷修复、JWT 会话校验、完整测试报告及任务台账/验收文档；另有此前形成的 `README.md` 与根目录 8 个交接文档。在用户确认提交前保持工作区文件状态。
- `project.config.json` 修改内容为小程序 AppID 和格式化改动，属于用户本机配置，不得暂存、提交、覆盖或回退。
- 不得自动处理其他分支。`main` 当前跟踪状态与 `origin/main` 存在领先和落后，未经用户授权不得自动合并、重置或强推。

### 7.2 实际工程与代码

- Java Maven Reactor：21 个项目，包括父聚合模块、公共、安全、基础设施、API 和 15 个业务/支撑子模块。
- 实际 Java 子模块：identity、organization、village、system、audit、task、product、inventory、order、payment、aftersale、logistics、review、teacher-wallet、finance。
- 尚未创建的规划模块：automobile、points、tourism、ai。
- Flyway：V1-V31。
- OpenAPI：`0.30.0`，123 个路径，143 个操作。
- 管理端：已有登录、组织和村庄、商品、商品审核、字典、评价、库存、订单、物流、售后、支付配置、运费配置，P4-009 的教师虚拟币、财务与佣金、支付退款对账和村级经营看板模块，以及 P4-010 的配置边界页。
- 小程序：已有启动、商品、购物车、订单、物流和售后页面，以及请求、会话、幂等和上传服务。
- Python AI：当前只有 `app/main.py` 健康接口、健康 Schema 和 1 项测试。
- 部署：尚未创建 `deploy/` 下的 Docker Compose 等生产编排文件。

## 8. 最近成果

最近 8 个提交形成了 P4-001 至 P4-008 的纵向交付；P4-009、P4-010 及 P4-011 阶段验收记录当前为本地未提交交付：

```text
3ad6fa7 feat: add leased async task worker and scheduling
136086d feat: add organization and village manager administration
85e3603 feat: add village manager operations and supervision
109bad4 feat: add payment reconciliation and monthly commission checks
a47c156 feat: add finance reporting and authorized export
8501ce1 feat: add commission rules accrual and refund adjustments
fba326a feat: add teacher wallet batch and migration operations
8f75825 feat: implement teacher virtual currency ledger
```

最近修改的核心模块：

- `teacher-wallet`
- `finance`
- `village`
- `payment`
- `task`
- `product`
- `identity` 和 `organization` 的受权目录能力
- `frontend/admin-web` 的组织、村庄负责人、工作台切换和 P4-009 四个领域模块
- `frontend/admin-web/src/modules/system` 的配置边界页
- `backend/java/cloud-dongshi-api` 的统一参数异常处理和认证/验收回归测试
- `system` 模块的配置白名单、边界视图与 `GET /api/v1/admin/config-boundaries`
- `infrastructure` 的本地 S3Mock 桶自动初始化、售后凭证文件归属绑定和 `file:read` 权限回填
- `frontend/admin-web/src/views/AftersaleAdminView.vue` 的凭证图片/视频预览
- 小程序 `services/upload.ts` 与售后页的 MIME 识别和上传错误提示
- `frontend/admin-web/vite.config.ts` 的生产分块优先级
- `backend/java/cloud-dongshi-security` 与 `identity` 的访问令牌会话校验

## 9. 测试与运行情况

### 9.1 当前验证基线

| 检查 | 结果 |
|---|---|
| 管理端 Node 测试 | 11 项通过 |
| 管理端 TypeScript + Vite 生产构建 | 通过；Element Plus 供应商块约 892 KB，保留真实体积警告 |
| 小程序 Node 测试 | 5 项通过 |
| 小程序 TypeScript 检查 | 通过 |
| Python AI Pytest | 1 项通过 |
| 后端完整 `verify` | 21 个模块成功；18 个套件、95 项、0 跳过、0 失败；API 85 项通过 |
| 配置边界真实 API | 已确认项 3、未确认边界 11、外部准备 5；未确认键写入 409、未知键与非法值 400 |
| 配置边界浏览器 | 运费、物流、积分、教师虚拟币、支付结算五个分页在 1440px 与 390px 无接口失败、页面错误或页面级横向溢出 |
| P4 真实 API 验收 | Sandbox 日对账重放同批次；XLSX 导出 2 工作表 6 行；临时负责人 `OPERATIONS`/平台监督 `SUPERVISION` 范围与撤销后 403；配置边界对象存储 `CONFIGURED_TEST_ONLY` 且生产关闭；真实支付 `realPaymentEnabled=false` |
| P4 浏览器验收 | 教师虚拟币、财务与佣金、支付退款对账、村级经营看板、配置边界五路由在 1440px 与 390px 无接口失败、页面错误或页面级横向溢出 |
| 售后凭证上传与互通 | 删除 S3Mock 桶后首次上传自动建桶；预签名 PUT 200、确认 `CLEAN/ACTIVE`、下载 200；V31 已应用；村级负责人 `file:read` 可取本村凭证；管理端售后详情真实图片加载（S3 200） |
| 后端健康接口 | `GET /api/v1/system/health` 返回 `UP` |
| 管理端页面入口 | `http://127.0.0.1:5173/platform/operations` 返回 HTTP 200 |
| 真实环境 API | 平台管理员 41/41、村级范围与越权 14/14 通过 |
| 浏览器真实环境 | 平台管理员 17 路由桌面、16 路由移动无接口/页面错误或溢出；7 项真实数据交互通过 |
| 登录与退出回归 | 错误密码、无工作台提示、平台/村级登录、401 刷新、退出失效和同浏览器账号切换通过 |

### 9.2 当前代码的后端测试报告

本轮 P4-011 独立 MySQL 8.4 临时库与 S3Mock 上的 `mvn verify` 结果：

- 21 个 Maven 模块全部成功；18 个测试套件，共 95 项。
- 0 失败，0 错误。
- 0 项跳过；API 85 项全部通过。
- `AsyncTaskIntegrationTest` 7 项全部通过。

本轮完成 `TASK-P4-011` 阶段验收：账本/余额与并发、佣金规则与退款追加、财务报表与 XLSX 导出、Sandbox 日对账幂等重放、月佣金核对、村级负责人授权与平台监督、异步任务租约与重试、配置边界均通过自动化或真实 API 取证；同时修复缺失/非法请求参数返回 500 的缺陷，统一返回 `400 COMMON_400`。P0-P4 已完成部分的历史回归报告见 [测试p0-p4已完成部分测试报告.md](docs/测试p0-p4已完成部分测试报告.md)；P4-010 证据见 [P4开发与验收说明.md](docs/development/P4开发与验收说明.md) 第 17 节，P4-011 阶段验收见第 18 节。

售后上传修复补充验证：S3Mock 重启缺桶时由本地存储适配器自动建桶；微信开发者工具日志进一步确认小程序 `readFile` 后的 `instanceof ArrayBuffer` 判断在跨上下文/视图对象下误拒绝，已改为兼容 `ArrayBuffer`/`ArrayBufferView` 并复制当前上下文缓冲区；新增 V31 后售后凭证可绑定可信村庄/组织并由村级负责人按 Data Scope 读取；管理端售后详情已能预览小程序上传的图片。详见 `docs/development/P3安全与一致性修复说明.md` 第 26 节。

### 9.3 尚需环境化复验

- 小程序在微信开发者工具中的真实媒体选择和上传交互仍需人工 GUI 验收。
- 真实微信支付、真实渠道对账、快递鸟生产、短信、对象存储和 AI 供应商未启用，不能将这些标为已验证。
- Redis 业务接入、备份恢复、性能压测和 Docker Compose 从零部署尚未进入 P7。

## 10. 已知问题与技术风险

1. P4 已完成验收并标记 `DONE`；P5、P6、P7 尚未完成，项目仍不具备生产上线条件。
2. 真实微信支付和真实渠道对账受 `GAP-006`，当前只支持 Sandbox 或禁用配置。
3. 佣金自动舍入、手续费、冲正、跨月和自动结算受 `GAP-007`。
4. 教师虚拟币审批阈值、异常大额、Excel 格式和最终报表维度受 `GAP-011`。
5. 真实 AI、物流、短信、对象存储和密钥管理受 `GAP-014/015`，生产启用前需外部准入。
6. 性能容量、RPO/RTO、安全测评和备份恢复目标受 `GAP-019`。
7. 正式财务口径受 `GAP-021`，隐私和保留受 `GAP-023`，品牌素材和真实域名备案受 `GAP-024`。
8. 历史运行检查保留两项非阻断警告：旧迁移的 MySQL 整数显示宽度提示、Flyway 与当前 H2 版本的兼容提示。当前测试通过，但升级时需复核。
9. 管理端生产构建保留 Element Plus 供应商块体积警告。已通过 Vue 运行时优先分块消除生产循环依赖，未提高告警阈值掩饰体积。
10. `docs/development/开发启动文档.md` 和 `docs/development/系统总体架构.md` 保留初始“无业务代码”段落，必须按 `DOCUMENT_INDEX.md` 的时效说明解释。
11. PRD 主文件位于项目目录之外且未纳入 Git；无法访问时只能标记为外部基线未现场校验。
12. `backend/java/com/yunshangdongshi/infrastructure/idempotency` 是未跟踪的空目录，不含代码，不影响构建；本次不删除用户工作区内容。
13. `project.config.json` 有用户未提交本机配置，必须保留。
14. OpenAPI 仍缺少恢复审计中发现的 23 个既有认证、用户、文件、审计类操作；不影响本轮运行测试，但应在 `TASK-P7-001` 前补齐。

## 11. 下一步

下一步执行 `TASK-P5-001`：实现广汽品牌、车型、图片、颜色/版本、价格来源和搜索；依赖已完成的 `TASK-P2-008`。开始前先读取 `docs/development/开发任务清单.md`、`业务模块设计.md`、`需求缺口与待确认事项.md`、`数据库设计文档.md` 和实际代码，不得把未确认的广汽、积分或文旅规则写成默认需求；`TASK-P5-004`、`TASK-P5-006` 继续受 `GAP-013/017` 阻断。
