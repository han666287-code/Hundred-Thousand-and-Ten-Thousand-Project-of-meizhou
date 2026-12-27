# 云上东石 V1.0 跨对话交接

## 1. 项目基本信息

| 项目 | 状态 |
|---|---|
| 项目名称 | 云上东石 V1.0 |
| 项目目录 | `D:\云上东石` |
| 项目目标 | 建设农产品交易、村级运营、教师虚拟币、财务佣金、广汽、文旅、AI 和运营管理一体化平台 |
| 总体架构 | 前后端分离 + Java 模块化单体 + 独立 Python AI 服务 |
| 当前分支 | `p5已完成` |
| 当前提交 | `852f8aa feat: complete P5 delivery and regression fixes` |
| 当前阶段 | P5 当前交付范围已完成；P6 待用户明确指示后开始 |
| P5 状态 | `DONE`（按用户确认的当前交付范围）：`TASK-P5-001` 至 `TASK-P5-003`、`TASK-P5-005`、`TASK-P5-007` 至 `TASK-P5-012` 当前范围完成；`P5-004`、`P5-006` 暂留空且仍为 `BLOCKED`，`GAP-013/017` 未关闭 |
| 下一任务 | P5 当前范围阶段验收完成；P6 为下一规划阶段但尚未开始，等待用户明确指示 |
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
- P5 当前验收：`docs/development/P5开发与验收说明.md`
- P0-P5 回归：`docs/测试p0-p5已完成部分测试报告.md`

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
- P5：`DONE`（当前交付范围；`TASK-P5-001` 至 `TASK-P5-003`、`TASK-P5-005`、`TASK-P5-007` 至 `TASK-P5-012` 当前范围完成；`P5-004/006` 暂留空并保持 `BLOCKED`）

### 4.2 当前阶段状态

当前 P5 已按用户确认的“阻塞问题暂留空、先完成阶段”口径完成当前交付范围：`TASK-P5-001` 至 `TASK-P5-003`、`TASK-P5-005`、`TASK-P5-007` 至 `TASK-P5-012` 当前范围完成。`TASK-P5-004` 积分和 `TASK-P5-006` 外部采集仍留空并保持 `BLOCKED`，`GAP-013/017` 未关闭，不得把边界页或不存在的业务页写成已实现能力。

P5-011 非阻塞页面已完成内容：

- 管理端新增广汽工作台、平台/村级文旅内容、平台/村级/广汽统计、平台/村级分享页，以及平台文旅采集未开放页、广汽积分未开放页；全部接入现有 Java API 和 Data Scope。
- 小程序新增车型列表/详情/活动、文旅列表/详情、分享落地和商品分享入口；车型 `REQUESTED`、活动报名 `SUBMITTED` 只展示为意向/提交，不表示确认或成交。
- 管理端 13 项 Node 测试与生产构建、小程序 11 项测试与 TypeScript 检查通过；P0-P5 回归在 1440×900/390×844 下检查 82 次真实 API 浏览器路由，0 问题，GAC 真实创建/上传/上架、平台文旅送审/审核/发布、统计重建和分享详情已验证。
- 修复广汽转化统计页 `ElStatistic.value` 格式化字符串告警；临时验收账号、车型、文旅、分享、上传会话、S3 对象和测试投影已清理，审计保留。微信开发者工具真实 GUI 验收仍需后续人工执行。
- P5-012 阶段验收：后端 24 套件 122 项（API 112）、MySQL 8.4 V1-V39、S3Mock、38 项真实 API 和 82 次浏览器检查通过；修复未知路由、缺失请求头和错误 HTTP 方法落入 500 的协议缺陷。完整记录见 `docs/测试p0-p5已完成部分测试报告.md`。

P5-001 已完成内容：

- 新增 `cloud-dongshi-automobile` 模块和 V32：`automobile_brand`、`automobile_model`、`automobile_model_image`、`automobile_model_color`、`automobile_model_version`、`automobile_price_source`。
- 新增 `automobile:read`、`automobile:manage` 权限和 `GAC_ADMIN` 标准角色；平台管理员仅补充 `automobile:read`。
- 公共匿名搜索/详情仅返回 `ON_SHELF` 且品牌 `ACTIVE` 的车型；管理端支持品牌、车型、图片、颜色、版本、指导价/经销商报价来源和历史、上架与下架。
- 品牌组固定 `GAC`；价格必须有来源和时间且只追加；下架不删除图片/颜色/版本/价格关联。

P5-002/P5-003 已完成内容：

- V33 落地咨询、试驾意向、客户线索、人工跟进和提醒配置；手机号加密/HMAC/后四位，同一用户线索归并但每次咨询/试驾独立，试驾固定 `REQUESTED` 非确认，提醒默认禁用且不自动发送。
- V34 落地版本化活动规则 JSON、活动报名快照、车型浏览事实和导出任务；报名只在活动已发布且当前版本开放时接受，状态固定 `SUBMITTED`，不判定资格/积分/名额。
- 公开车型返回内部数值 `modelId`；统计按 `GAC_CONVERSION_FACTOR_V1` 返回浏览/咨询/试驾意向事实和比率，并公开来源表与除零口径。
- `automobile:report:export` 与 `automobile:read` 分离且只授予 `GAC_ADMIN`；支持线索、咨询、试驾、报名和转化 5 类 XLSX 导出，任务和审计留痕，平台只读账号和普通用户拒绝。

P5-005 已完成内容：

- 新增 `cloud-dongshi-tourism` 和 V35 四张表：文旅分类、内容、不可覆盖版本、追加审核/发布/下架记录；预置六个 PRD 分类。
- 公共内容必须送审并由 `tourism:review` 审核后发布；村级内容只允许授权村庄当前有效负责人写入并可直接发布，平台不能代发；跨村读写拒绝。
- 平台可监督下架并记录原因，公开端立即隐藏；平台下架后的村级修正版本须平台审核后发布；更新追加版本，旧发布版在新版发布前保持公开。
- 有效期结束后公开查询自动隐藏但历史和版本不删除；不创建采集许可/任务/候选，不抓商品、不自动发布、不硬编码景点复核周期。

P5-007 已完成内容：

- V36 新增 `government_service_column` 和 `government:read/manage`，不预置具体栏目、不写入既有配置白名单。
- 支持公开信息与外部入口两种互斥模式；外部地址仅接受安全 http/https，来源、责任主体和跳转提示必填，全部响应固定 `handlingAvailable=false`。
- 管理端新增 `/platform/government-columns`，支持空状态、新建、编辑、排序和启停；小程序新增独立政务页和首页入口，外部入口先展示提示后复制链接，不宣称 web-view 已接通。

P5-008 已完成内容：

- V37 新增公告、公告已读、用户业务消息和订阅投递表；公告发布主体/范围按平台、村级、广汽角色隔离，发布后不可修改，只可监督下架。
- 消息中心聚合用户业务消息与可见公告，支持未读数和幂等已读；订单创建接入真实业务消息。
- 订阅发送复用任务租约，默认 `NOTIFICATION_PROVIDER=disabled` 并保留失败；`sandbox` 仅测试且生产关闭，支持自动重试与人工失败重试。
- 管理端新增三个工作台的公告管理和平台订阅投递页；小程序新增消息中心与首页入口。

P5-009 已完成内容：

- V38 新增 `share_link`、`share_visit`、`share_order_attribution` 和 `share:read`；分享码数据库唯一，访问与订单归因分表保存，订单归因以订单号唯一且不覆盖首次来源。
- PRD 只确认商品详情分享入口，当前目标解析只开放 `PRODUCT`；商品模块通过 `ShareTargetResolver` 公开端口校验当前公开商品，草稿、下架和不存在商品不能分享或访问。
- 登录用户可创建并停用本人分享码；公开解析和访问追加支持匿名/登录。访问只追加事实，不计成交；来源文本原样记录，不预设未确认渠道枚举。
- 订单创建显式携带 `shareCode` 时，只在真实订单事务内写入归因；无效、停用、跨村或目标商品不在订单中会整体回滚订单与库存预留，幂等重放不重复归因或改写来源。
- 管理查询 `GET /api/v1/admin/shares` 与详情按 `share:read` + 村庄 Data Scope 过滤；村级跨村详情/过滤 403，平台可查看全部。管理端分享页已在 P5-011 完成；当前不提供分享导出。
- 不开发多级分销、奖励、自动佣金、设备长期跟踪或未确认归因窗口；完整 MySQL/S3 回归为 23 套件、118 项、0 失败、0 跳过（API 108），OpenAPI `0.37.0`（191 路径、224 操作、349 schema）。

P5-010 已完成内容：

- V39 新增 `metric_definition`、`analytics_projection` 和 `analytics:read`、`analytics:automobile:read`、`analytics:rebuild`；`CORE_FACT_V1` 登记 12 个来源事实口径，覆盖订单、支付、物流、广汽、消息和分享，不把未确认正式经营 KPI、成交转化、结算或会计结论写入默认口径。
- 日投影按指标版本、UTC 业务日、平台/广汽/村庄范围唯一保存聚合值、样本数、来源最大编号和 SHA-256 摘要；普通查询只读投影，按 `analytics:read`/`analytics:automobile:read` + Data Scope 过滤，不扫描来源写实体绕过业务授权。
- `POST /api/v1/admin/analytics/rebuild` 仅平台 `analytics:rebuild` 账号可执行；事务内锁定指标版本、替换目标日期范围并从来源事实重建，源表只读，重复重建幂等且写审计。
- 平台可查询平台/村庄/广汽全部授权指标，村级负责人仅看授权村庄的订单/支付/物流/分享指标，广汽管理员仅看三个 GAC 范围指标；跨村或无权限返回 403。
- 当时 P5-010 专项完整回归为 24 套件、120 项、0 失败、0 跳过（API 110），OpenAPI `0.38.0`（195 路径、228 操作、360 schema）；本轮补充协议异常回归后为 122 项（API 112），`GAP-022` 保持开放。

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

- P5-011、P5-012：当前交付范围 `DONE`；P5-004、P5-006：按用户要求暂留空，状态保持 `BLOCKED`
- P6-001 至 P6-010：`TODO`
- P7-005、P7-006、P7-007：`BLOCKED`；其余 P7 任务：`TODO`

### 4.4 阻塞项

当前没有阻断技术开发的新增 GAP。明确受阻断的后续任务：

- `TASK-P5-004`：受 `GAP-013`，用户明确本轮暂留空
- `TASK-P5-006`：受 `GAP-017`，用户明确本轮暂留空
- `TASK-P7-005`、`TASK-P7-007`：受 `GAP-019`
- `TASK-P7-006`：受 `GAP-023`
- `TASK-P7-012`：仍为 `TODO`，生产阻断 GAP 未关闭或未明确禁用对应功能前不能通过验收

## 5. 当前代码与 Git 状态

### 5.1 Git

- 当前分支：`p5已完成`
- 当前 HEAD：`852f8aa feat: complete P5 delivery and regression fixes`
- 远程：`https://github.com/han666287-code/Hundred-Thousand-and-Ten-Thousand-Project-of-meizhou.git`
- 跟踪：`origin/p5已完成`
- 当前分支与 `origin/p5已完成` 同步，P5 交付提交已经推送。
- 暂存区：无修改。
- 用户本机未提交配置：`project.config.json`。
- 本轮跨对话交接文档持久化：`AGENTS.md`、`HANDOFF.md`、`DOCUMENT_INDEX.md`、`PROJECT_OVERVIEW.md`、`DEVELOPMENT_PROGRESS.md`、`REQUIREMENT_GAPS.md`、`TECHNICAL_DECISIONS.md`、`docs/测试p0-p5已完成部分测试报告.md`、`docs/development/技术栈.md`、`docs/development/P5开发与验收说明.md`、`docs/development/系统总体架构.md`、`docs/development/开发启动文档.md`、`docs/development/前端架构设计.md`、`docs/development/后端架构设计.md`、`docs/development/数据库设计文档.md`、`frontend/admin-web/README.md`、`backend/java/README.md`、`database/migrations/README.md`、`miniprogram/consumer/README.md`、`services/ai-service/README.md`。
- P5 代码、V32-V39 迁移、OpenAPI `0.38.0`、测试、页面和验收报告均已包含在 `852f8aa` 提交中，不再属于未提交修改。
- `project.config.json` 包含本机小程序 AppID 和格式化改动，必须保持未暂存、未提交、未覆盖、未回退。
- `main` 在本次审计时存在本地领先和落后远端的状态，未获用户授权不得合并、重置或强推。

后续对话仍必须以实时 `git status` 为准，不得只照抄本快照。

### 5.2 实际工程

- Java Maven Reactor 共 23 个项目。
- 17 个实际子模块：identity、organization、village、system、audit、task、product、inventory、order、payment、aftersale、logistics、review、teacher-wallet、finance、automobile、tourism。
- 规划但尚未存在的 Java 模块：points、ai。
- Flyway：V1-V39。
- 数据库：V1-V39 共创建 109 张表；points、ai、授权采集和通用发件箱表尚未创建。
- OpenAPI：`0.38.0`，195 个路径，228 个操作，360 个 schema。
- Java 源码：391 个主代码文件、24 个测试文件、67 个 Controller；测试报告为 24 套件 122 项。
- 管理端：51 个 Vue 页面/组件文件；当前实际模块为 analytics、automobile、finance、government、messages、reconciliation、shares、system、teacher-wallet、tourism、village-operations；积分与外部采集仍无业务页。
- 小程序：当前登记 14 个页面，包括启动/首页入口、消息中心、政务服务、广汽车型/详情/活动、文旅列表/详情、分享、商品、购物车、订单、物流和售后。
- Python AI：当前只有健康接口和 1 项测试。
- `deploy/`：尚无 Docker Compose 生产部署文件。

### 5.3 当前运行观测

本次跨对话交接审计与环境启动时（2026-12-27 16:41，UTC+08:00）：

- Java 后端 PID `16452`，`http://127.0.0.1:8080/api/v1/system/health` 返回 `UP`。
- 管理端 Vite 监听 `http://127.0.0.1:5173`，HTTP `200`。
- Python AI 骨架服务 PID `20788`，`http://127.0.0.1:8000/internal/v1/health` 返回 `UP`；业务 AI 尚未实现。
- Docker 中 MySQL `13306`、Redis `6379` 和 S3Mock `9090` 处于运行状态；预览库 `cloud_dongshi` 为 Flyway V39。
- 本轮文档审计未修改数据库、验证数据或业务代码。进程 PID 在后续对话中可能变化，新对话必须重新检查。

## 6. 最近开发成果与测试

最近 8 个提交完成了 P4-001 至 P4-008；`b512863` 提交了 P4-009 至 P4-011 与售后修复；`852f8aa` 已提交并推送 P5-001 至 P5-003、P5-005、P5-007 至 P5-012 当前范围交付和 P0-P5 回归修复：

```text
852f8aa feat: complete P5 delivery and regression fixes
b512863 feat: complete P4 operations and finance delivery
3ad6fa7 feat: add leased async task worker and scheduling
```

本轮独立 MySQL 8.4 与 S3Mock 上的后端 Surefire 报告：

- 23 个 Maven 模块全部成功；24 个测试套件，122 项测试（API 112 项）。
- 0 失败，0 错误。
- 0 项跳过。
- `AdminAuthIntegrationTest` 5 项通过，新增未知路由 404、缺失请求头 400、错误方法 405 回归。
- `AsyncTaskIntegrationTest` 7 项通过。
- `AutomobileIntegrationTest` 10 项、`TourismIntegrationTest` 4 项、`GovernmentServiceIntegrationTest` 3 项、`MessageAnnouncementIntegrationTest` 3 项、`ShareAttributionIntegrationTest` 3 项、`AnalyticsProjectionIntegrationTest` 2 项通过；统计测试覆盖来源事实聚合、版本化日投影、重建幂等/审计、查询不扫描源表、角色和村庄范围拒绝。

- MySQL 8.4 临时库执行 V1-V39 成功，`metric_definition` 为 12 项；预览库 `cloud_dongshi` 也已升级到 V39。
- 真实环境回归：38 项 API 权限与协议检查全部通过；未知路由返回 `404 COMMON_404`、缺失请求头返回 `400 COMMON_400`、错误方法返回 `405 COMMON_405`。
- 管理端 13 项 Node 测试、TypeScript/Vite 构建通过；小程序 11 项 Node 测试和 TypeScript 检查通过；Python AI 1 项测试通过。
- 浏览器真实环境：平台 24、广汽 5、村级 12 个路由在 1440×900/390×844 下共 82 次检查，0 问题。
- OpenAPI 升级到 `0.38.0`，195 个路径、228 个操作、360 个 schema；引用和 operationId 无缺失或重复。
- P5 证据见 `docs/development/P5开发与验收说明.md` 第 1-16 节；P0-P5 回归见 `docs/测试p0-p5已完成部分测试报告.md`；P0-P4 历史回归见 `docs/测试p0-p4已完成部分测试报告.md`，P4 证据见 `docs/development/P4开发与验收说明.md`。真实支付、真实物流、对象存储生产、AI 业务和微信开发者工具真实设备交互仍不能标为已验证。

## 7. 当前问题与风险

1. P5 当前交付范围已完成并通过阶段验收；`TASK-P5-004` 积分和 `TASK-P5-006` 外部采集按用户要求暂留空且保持 `BLOCKED`，`GAP-013/017` 未关闭；P6、P7 尚未开始，项目仍不具备生产上线条件。
2. 真实支付和真实渠道对账受 `GAP-006`。
3. 自动舍入、手续费、冲正、跨月和自动结算受 `GAP-007`。
4. 虚拟币阈值、异常大额和最终报表维度受 `GAP-011`。
5. 真实 AI、物流、短信和对象存储受 `GAP-014/015`。
6. 性能、容量、备份恢复和安全测评目标受 `GAP-019`。
7. 正式财务口径、隐私保留和品牌发布材料受 `GAP-021/023/024`。
8. 管理端生产构建保留 Element Plus 供应商块体积警告；已修正 Vue/Element Plus 分块优先级以消除循环依赖，未提高告警阈值。
9. PRD 主文件位于项目外桌面目录，未纳入 Git；2026-12-27 本机审计确认文件存在且可读取（90,049 字节，1,250 个非空段落），新环境无法访问时仍应标记为“外部基线未现场校验”。
10. `开发启动文档.md` 和 `系统总体架构.md` 保留 P1 前历史起点说明，正文已明确标注“历史起点/不代表当前仓库”；当前状态以 `HANDOFF.md`、`DEVELOPMENT_PROGRESS.md` 和实时 Git 为准。
11. 历史运行检查保留 MySQL 整数显示宽度和 H2/Flyway 版本提示，当前测试通过，但升级时必须复核。
12. `backend/java/com/yunshangdongshi/infrastructure/idempotency` 是未跟踪的空目录，不含代码，不影响构建；本次未删除。
13. OpenAPI 仍缺少恢复审计发现的 23 个既有认证、用户、文件、审计类操作，并含 1 个未被引用的空占位 schema `InventoryInventoryListResponsePlaceholder`；应在 `TASK-P7-001` 前核对并清理，当前未改动契约文件。
14. `GAP-016` 未关闭：真实广汽车型资料、自动分配、未跟进阈值、试驾时段、活动资格/名额/积分规则和正式指标口径未提供；当前提供通用车型目录、人工线索流程、版本化规则 JSON、事实统计和通用管理端/小程序页面，不硬编码销售或资格规则。
15. `GAP-017` 未关闭：文旅采集来源/许可、去重阈值、复核周期、活动、具体政务栏目清单及外部平台域名/对接方式未确认；V35 仅实现人工文旅内容流转，V36 只提供空表配置、公开信息和外部入口提示，P5-011 只增加明确未开放边界页；P5-008 已具备站内消息能力，但村庄文旅发布后“通知学校”的接收角色/名单仍需业务确认；小程序外部入口当前复制链接。
16. `GAP-015` 未关闭：微信订阅消息真实模板、业务域名、凭据和供应商准入未确认；当前 provider 默认 `disabled`，`sandbox` 仅测试且 `productionEnabled=false`，站内消息历史与外部送达结果独立。
17. `GAP-022` 未关闭：当前 `CORE_FACT_V1` 只发布可追溯到来源字段的事实指标，不视为正式经营 KPI、成交转化、结算或会计结论；其他分享目标、归因窗口、奖励/佣金和多级关系也未确认，不得从现有投影推定已确认。

## 8. 下一步开发任务

当前没有继续 P5 的无阻塞任务：`TASK-P5-004/006` 按用户要求暂留空，`GAP-013/017` 保持开放。下一规划阶段为 P6，但本轮不自动开始；只有用户明确发出进入 P6 的指令后，才可启动 `TASK-P6-001`。

目标：

- 进入 P6 后先读取 P6 任务、`GAP-014`、AI 服务边界和 Java/Python 分层约束。
- Python 只执行 AI 能力，不连接核心 MySQL，不直接写订单、支付、库存、积分、虚拟币、佣金、财务或内容发布状态。
- 真实 AI 供应商、模型、成本和合规继续按 `GAP-014` 管理；没有准入时只能建设测试适配器和人工降级路径。

涉及模块：

- 后端：规划中的 `MOD-AI`、Java AI 任务/开关/额度/审核端口和独立 `services/ai-service`。
- 前端：管理端 AI 配置/任务/结果审核和小程序商品/客服/文旅人工确认入口，遵循现有 Vue/原生小程序模式。
- 契约与数据库：如新增接口或表，先完成设计并同步 OpenAPI、Flyway 和正式文档；不为空壳预建目录。

前置条件：

- 读取 `AGENTS.md`、`HANDOFF.md`、`DOCUMENT_INDEX.md`、`DEVELOPMENT_PROGRESS.md`、`DEVELOPMENT_PLAN.md`、`REQUIREMENT_GAPS.md`、`业务模块设计.md`、`系统总体架构.md`、`后端架构设计.md`、`前端架构设计.md` 和 P6 任务。
- 核对实时 `git status`、实际模块、迁移、OpenAPI、Python 服务和测试；不得把 P5 当前范围完成写成 P5-004/006 已实现或生产可上线。
- 任何未确认供应商、模型、合规、接口缺口、报错或文档冲突先暂停并询问用户；不得自行关闭 GAP。

验收标准：

- AI 服务与 Java 核心数据隔离，Python 不连接核心 MySQL；Java 开关、权限、额度、任务租约和人工确认有效。
- 供应商不可用时核心人工流程继续可用；AI 输出不直接改交易、积分、财务或发布状态。
- 自动化、真实 API、页面和降级测试通过，不关闭未确认 GAP。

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

最后更新时间：2026-12-27 16:41（UTC+08:00）。

交接基线提交：`852f8aa`，分支 `p5已完成`。

下一次必须更新时间：用户确认进入 P6、Git 分支或工作区发生重要变化、发现新 GAP、完成新的阶段验收或准备提交/推送时。
