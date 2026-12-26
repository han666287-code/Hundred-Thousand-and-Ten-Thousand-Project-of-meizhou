# 云上东石 V1.0 跨对话交接

## 1. 项目基本信息

| 项目 | 状态 |
|---|---|
| 项目名称 | 云上东石 V1.0 |
| 项目目录 | `D:\云上东石` |
| 项目目标 | 建设农产品交易、村级运营、教师虚拟币、财务佣金、广汽、文旅、AI 和运营管理一体化平台 |
| 总体架构 | 前后端分离 + Java 模块化单体 + 独立 Python AI 服务 |
| 当前分支 | `p4开发` |
| 当前提交 | `3ad6fa7 feat: add leased async task worker and scheduling` |
| 当前阶段 | P4 已完成验收，下一阶段 P5 尚未开始 |
| P4 状态 | `DONE`，`TASK-P4-001` 至 `TASK-P4-011` 全部 `DONE` |
| 下一任务 | `TASK-P5-001` 广汽品牌与车型 |
| 生产状态 | 不具备生产上线条件 |

## 2. 项目文档入口

新对话必须按以下顺序读取：

1. `AGENTS.md`
2. `HANDOFF.md`
3. `DOCUMENT_INDEX.md`
4. `DEVELOPMENT_PROGRESS.md`
5. `DEVELOPMENT_PLAN.md`
6. `REQUIREMENT_GAPS.md`
7. 与当前任务相关的正式文档

当前核心正式文档：

- 技术路线：`docs/development/技术栈.md`
- 总体架构：`docs/development/系统总体架构.md`
- 前端架构：`docs/development/前端架构设计.md`
- 后端架构：`docs/development/后端架构设计.md`
- 数据库：`docs/development/数据库设计文档.md`
- 模块：`docs/development/业务模块设计.md`
- 阶段：`docs/development/开发阶段规划.md`
- 任务：`docs/development/开发任务清单.md`
- 启动配置：`docs/development/开发启动文档.md`
- GAP：`docs/development/需求缺口与待确认事项.md`
- API：`docs/api/openapi.yaml`
- P3 验收：`docs/development/P3安全与一致性修复说明.md`
- P4 当前验收：`docs/development/P4开发与验收说明.md`

## 3. 已确认的核心决策

### 3.1 业务和架构

- Java 是唯一核心业务后端。
- Python 只负责 AI，不连接核心 MySQL，不直接修改业务数据。
- V1.0 不拆微服务。
- 管理端、小程序、Java 后端和 Python 服务独立构建和部署。
- Java 按业务领域模块化，模块内保持接口、应用、领域、持久化和基础设施分层。
- 禁止巨型 Controller、巨型 Service、万能 Utils 和跨模块写表。

### 3.2 技术栈

- 管理端：Vue 3 + TypeScript + Vite + Element Plus + Vue Router + Pinia + Axios。
- 小程序：微信原生小程序 + TypeScript + WXML + WXSS。
- Java：Java 25 + Spring Boot 4.2.1 + MyBatis-Plus 3.5.19 + Spring Security 7.2.1 + Maven 3.9.16。
- 测试：JUnit Jupiter 6.1.3、Spring Boot Test、Pytest。
- AI：Python 3.13 + FastAPI + Pydantic 2.x。
- 数据库：MySQL 8.4 LTS + InnoDB + utf8mb4 + Flyway。
- 缓存：Redis，不能作为交易、库存、余额和权限最终事实源。
- API：RESTful + OpenAPI。
- 部署：Docker + Docker Compose，生产编排尚未实现。

### 3.3 权限、安全和数据

- 采用 RBAC + Data Scope，后端强制执行。
- `organization_id` 与 `village_id` 分离。
- 一人多村、一村多人和审批制度仍受 `GAP-005`。
- 支付、退款、库存、虚拟币、未来积分和佣金使用可追溯记录或追加账本。
- 支付回调必须验签、校验金额、幂等处理并保留查询和对账。
- 真实支付、真实 AI、真实物流和外部生产服务分别受 `GAP-006/014/015`。
- 未确认佣金口径受 `GAP-007/021`，不得自动舍入、结算或生成会计凭证。

### 3.4 已否决路线

不采用 Taro、React、Next.js、NestJS、Prisma、PostgreSQL；V1.0 不以 Kubernetes、Elasticsearch、服务注册中心或 RabbitMQ 为前置依赖。

## 4. 当前开发进度

### 4.1 已完成阶段

- P1：`DONE`
- P2：`DONE`
- P3：`DONE`
- P4：`DONE`（`TASK-P4-001` 至 `TASK-P4-011`）

### 4.2 当前阶段状态

当前没有登记为 `IN_PROGRESS` 的单项任务。`TASK-P4-011` 已完成，P4 阶段已标记为 `DONE`；下一阶段 P5 尚未开始。

P4 已完成内容：

- V23/V24 教师虚拟币账户、追加账本、批量发放、迁移、双人纠正和异常队列。
- V25 佣金规则版本、订单快照、成交计提和退款追加调整。
- V26 财务事实查询、范围隔离、XLSX 导出和审计。
- V27 支付退款日对账、差异分类、人工队列和月佣金核对。
- V28 村级负责人授权、平台监督只读和经营看板。
- V29 管理端组织/村庄页面、负责人配置和工作台切换。
- V30 通用异步任务、租约、续租、重试、人工重试、支付超时和对账调度。
- 管理端 P4-009 教师虚拟币、佣金与财务事实、支付退款对账和村级经营看板模块。
- `TASK-P4-010` 配置白名单、配置边界接口、外部准备状态和管理端配置边界页；未确认值保持为空或禁用，不新增业务默认值。
- `TASK-P4-011` 阶段验收：自动化、真实 MySQL/API、导出、数据范围、异步任务和浏览器五路由验收通过；修复请求参数错误 500 → 400。

### 4.3 未开始任务

- P5-001、P5-002、P5-003、P5-005、P5-007 至 P5-012：`TODO`；P5-004、P5-006：`BLOCKED`
- P6-001 至 P6-010：`TODO`
- P7-005、P7-006、P7-007：`BLOCKED`；其余 P7 任务：`TODO`

### 4.4 阻塞项

当前没有阻断技术开发的新增 GAP。明确受阻断的后续任务：

- `TASK-P5-004`：受 `GAP-013`
- `TASK-P5-006`：受 `GAP-017`
- `TASK-P7-005`、`TASK-P7-007`：受 `GAP-019`
- `TASK-P7-006`：受 `GAP-023`
- `TASK-P7-012`：仍为 `TODO`，生产阻断 GAP 未关闭或未明确禁用对应功能前不能通过验收

## 5. 当前代码与 Git 状态

### 5.1 Git

- 当前分支：`p4开发`
- 当前 HEAD：`3ad6fa7`
- 远程：`https://github.com/han666287-code/Hundred-Thousand-and-Ten-Thousand-Project-of-meizhou.git`
- 跟踪：`origin/p4开发`
- 当前分支与 `origin/p4开发` 同步。
- 暂存区：无修改。
- 工作区存在用户的既有未提交修改：`project.config.json`。
- 当前未提交修改：`TASK-P4-009` 管理端模块、`TASK-P4-010` 配置边界后端/前端与 OpenAPI、`TASK-P4-011` 阶段验收与统一参数异常修复、售后凭证上传/管理端互通修复与 V31、登录与退出缺陷修复、JWT 会话校验、测试报告及任务台账/验收文档；另有根目录 8 个交接文档。
- `project.config.json` 包含本机小程序 AppID 和格式化改动，必须保持未暂存、未提交、未覆盖、未回退。
- `main` 在本次审计时存在本地领先和落后远端的状态，未获用户授权不得合并、重置或强推。

后续对话仍必须以实时 `git status` 为准，不得只照抄本快照。

### 5.2 实际工程

- Java Maven Reactor 共 21 个项目。
- 15 个实际子模块：identity、organization、village、system、audit、task、product、inventory、order、payment、aftersale、logistics、review、teacher-wallet、finance。
- 规划但尚未存在的 Java 模块：automobile、points、tourism、ai。
- Flyway：V1-V31。
- OpenAPI：`0.30.0`，123 个路径，143 个操作。
- 管理端：已有基础页面、P4-009 的教师虚拟币、财务与佣金、支付退款对账和村级经营看板领域模块，以及 P4-010 的配置边界页。
- 小程序：已有启动、商品、购物车、订单、物流和售后页面。
- Python AI：当前只有健康接口和 1 项测试。
- `deploy/`：尚无 Docker Compose 生产部署文件。

### 5.3 当前运行观测

本次 P4-011 阶段验收时（2026-12-26 16:15，UTC+08:00）：

- Java 健康接口 `http://127.0.0.1:8080/api/v1/system/health` 返回 `UP`。
- 管理端 `http://127.0.0.1:5173/platform/operations` 返回 HTTP 200。
- Docker 中 MySQL `13306`、Redis `6379` 和 S3Mock `9090` 处于运行状态。
- 这些进程在后续对话中可能已停止，新对话必须重新检查，不得假设仍然在线。

## 6. 最近开发成果与测试

最近 8 个提交完成了 P4-001 至 P4-008，P4-009、P4-010、P4-011 为当前未提交交付：

```text
3ad6fa7 feat: add leased async task worker and scheduling
```

本轮 P4-011 阶段验收重新执行：

- 管理端 Node 测试：11 项通过。
- 管理端 TypeScript 与 Vite 生产构建：通过；Element Plus 供应商块约 892 KB，保留真实体积告警。
- 后端 21 模块 `mvn verify` 成功；18 个套件、95 项、0 跳过、0 失败，API 85 项全部通过。
- 真实 API：配置边界 14 项/5 项外部准备且生产开关全为 `false`；真实支付 `realPaymentEnabled=false`；Sandbox 日对账同业务日重放同批次；财务事实查询 6 单、XLSX 导出 2 工作表 6 行（`VILLAGE:1`）；异步任务 100 条均 `SUCCEEDED`，仅见支付超时和商品周期类型；月佣金核对发现 5 项缺失计提（预览演示订单无规则），不自动结算。
- 村级负责人真实数据范围：临时负责人经营看板 `OPERATIONS`，异步任务、财务报表、负责人管理和配置边界 403；撤销后看板 403；平台管理员看板 `SUPERVISION`。
- 管理端浏览器：教师虚拟币、财务与佣金、支付退款对账、村级经营看板、配置边界五路由桌面 1440px 与移动 390px 无接口失败、页面错误或页面级横向溢出。
- 售后凭证上传修复：S3Mock 缺桶时首次上传自动创建 `cloud-dongshi` 桶，预签名 PUT 200、确认 `CLEAN/ACTIVE`、下载 200；开发者工具日志确认并修复小程序 `readFile` 后的跨上下文 `ArrayBuffer` 判断；V31 已应用，村级负责人可通过 `file:read` 和 Data Scope 读取本村凭证，管理端售后详情实际加载图片凭证。
- 小程序 Node 5 项与 TypeScript 检查通过；Python AI 1 项通过；此前 P1-P4 回归结论继续有效。

本轮独立 MySQL 8.4 与 S3Mock 上的后端 Surefire 报告：

- 18 个测试套件，95 项测试（API 85 项）。
- 0 失败，0 错误。
- 0 项跳过。
- `AsyncTaskIntegrationTest` 7 项通过。

P4-011 验收同时修复了缺失/非法请求参数落入 `COMMON_500` 的缺陷，现统一返回 `400 COMMON_400`，并由 `AdminAuthIntegrationTest` 回归覆盖。P0-P4 已完成部分的历史回归报告见 `docs/测试p0-p4已完成部分测试报告.md`，P4-010 证据见 `docs/development/P4开发与验收说明.md` 第 17 节，P4-011 阶段验收见第 18 节。真实支付、真实物流、S3 生产、AI 业务和微信开发者工具交互仍不能标为已验证。

## 7. 当前问题与风险

1. P4 已完成验收并标记 `DONE`；P5、P6、P7 尚未完成，项目仍不具备生产上线条件。
2. 真实支付和真实渠道对账受 `GAP-006`。
3. 自动舍入、手续费、冲正、跨月和自动结算受 `GAP-007`。
4. 虚拟币阈值、异常大额和最终报表维度受 `GAP-011`。
5. 真实 AI、物流、短信和对象存储受 `GAP-014/015`。
6. 性能、容量、备份恢复和安全测评目标受 `GAP-019`。
7. 正式财务口径、隐私保留和品牌发布材料受 `GAP-021/023/024`。
8. 管理端生产构建保留 Element Plus 供应商块体积警告；已修正 Vue/Element Plus 分块优先级以消除循环依赖，未提高告警阈值。
9. PRD 主文件位于项目外桌面目录，未纳入 Git；新环境无法访问时应标记为“外部基线未现场校验”。
10. `开发启动文档.md`、`系统总体架构.md` 和 `技术栈.md` 含有历史时点段落，按 `DOCUMENT_INDEX.md` 的时效说明读取。
11. 历史运行检查保留 MySQL 整数显示宽度和 H2/Flyway 版本提示，当前测试通过，但升级时必须复核。
12. `backend/java/com/yunshangdongshi/infrastructure/idempotency` 是未跟踪的空目录，不含代码，不影响构建；本次未删除。
13. OpenAPI 仍缺少恢复审计发现的 23 个既有认证、用户、文件、审计类操作，应在 `TASK-P7-001` 前补齐。

## 8. 下一步开发任务

下一任务：`TASK-P5-001`，优先级 P0。

目标：

- 实现广汽品牌、车型、图片、颜色/版本、价格来源和搜索。
- 只维护广汽品牌；价格必须有来源和时间；下架保留关联；不把未确认的车型、活动、积分或线索规则写成默认产品规则。

涉及模块：

- 后端：规划 `automobile` 模块及必要的基础设施/文件/权限接入。
- 前端与契约：按正式任务核对管理端广汽工作台、车型/价格/搜索接口及 OpenAPI 契约。
- 文档：`业务模块设计.md`、`数据库设计文档.md`、`开发任务清单.md`、`需求缺口与待确认事项.md`、`DEVELOPMENT_PROGRESS.md`、`HANDOFF.md`。

前置条件：

- 读取 `AGENTS.md`、`HANDOFF.md`、`DOCUMENT_INDEX.md`、`DEVELOPMENT_PROGRESS.md`、`DEVELOPMENT_PLAN.md`、`REQUIREMENT_GAPS.md`、`业务模块设计.md`、`数据库设计文档.md` 和对应任务。
- 核对实时 `git status`、实际模块、迁移、OpenAPI 和权限；确认 `TASK-P2-008` 已完成及 `GAP-016` 的配置化边界。
- 任何未确认业务规则、接口缺口、报错或文档冲突先暂停并询问用户；不得自行关闭 GAP。

验收标准：

- 广汽品牌和车型数据结构、图片/颜色/版本和价格来源可追溯；只维护广汽品牌；下架不删除关联。
- 价格来源和时间可核验；搜索与权限/数据范围正确；未确认的线索分配、积分、活动和统计口径保持配置化或人工处理。
- 通过对应单元/集成测试、迁移、接口契约和前后端构建；不关闭 `GAP-016` 或其他 GAP。

## 9. 新对话启动要求

新对话必须按以下 11 步恢复：

1. 读取 `AGENTS.md`。
2. 读取 `HANDOFF.md`。
3. 读取 `DOCUMENT_INDEX.md`。
4. 按文档索引读取必要正式文档。
5. 执行 `git status`、`git branch -vv`，检查暂存区、工作区和分支。
6. 检查最近提交历史和未提交修改。
7. 对照 `DEVELOPMENT_PLAN.md`、`DEVELOPMENT_PROGRESS.md` 与实际代码结构。
8. 核对当前任务状态、模块、迁移、OpenAPI 和测试。
9. 检查文档冲突、GAP、资料缺失和运行环境状态。
10. 输出项目恢复报告，包括代码状态、进度、风险和下一任务。
11. 等待用户明确确认后再继续开发，恢复阶段不得修改需求、代码、数据库或开始无关任务。

建议第一条启动指令：

```text
请先读取根目录的 AGENTS.md 和 HANDOFF.md，再按 HANDOFF.md 的恢复流程读取 DOCUMENT_INDEX.md 和必要正式文档；随后检查 Git 状态、最近提交及实际代码，输出项目恢复报告。在我明确确认前，不得修改需求、代码或数据库，也不得开始无关开发任务。
```

## 10. 更新时间

最后更新时间：2026-12-26 16:15（UTC+08:00）。

交接基线提交：`3ad6fa7`。

下一次必须更新时间：开始或完成 `TASK-P5-001`、阶段状态变化、Git 分支或工作区发生重要变化、发现新 GAP 或进入下一阶段时。
