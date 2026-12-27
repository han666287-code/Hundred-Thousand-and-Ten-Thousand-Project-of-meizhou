# 云上东石 V1.0 当前开发进度

## 1. 快照信息

| 项目 | 当前结果 |
|---|---|
| 状态快照时间 | 2026-12-27 16:41（UTC+08:00） |
| 当前分支 | `p5已完成` |
| 当前提交 | `852f8aa feat: complete P5 delivery and regression fixes` |
| 当前开发阶段 | P5 当前交付范围已完成；P6 尚未开始 |
| P5 结论 | `DONE`（按用户确认的当前交付范围）：`TASK-P5-001` 至 `TASK-P5-003`、`TASK-P5-005`、`TASK-P5-007` 至 `TASK-P5-012` 当前范围完成；`P5-004`、`P5-006` 按用户要求暂留空且仍为 `BLOCKED`，`GAP-013/017` 未关闭 |
| 下一任务 | P5 当前范围阶段验收完成；下一规划阶段为 P6，但本轮未开始，需用户明确指示后再进入 |
| 总体生产状态 | 不具备生产上线条件 |

本文件状态以实际代码、Flyway 迁移、测试、Git 和阶段验收文档为依据，不依据聊天中的口头进度判断。

## 2. 阶段进度

| 阶段 | 状态 | 说明 |
|---|---|---|
| P1 技术基线与工程初始化 | `DONE` | 四工程基础、版本兼容、Flyway、安全和 CI 已完成 |
| P2 基础架构、组织、用户、权限和数据库 | `DONE` | 身份、组织、权限、村庄、文件、审计和两端基础壳已完成 |
| P3 电商核心业务 | `DONE` | `TASK-P3-001` 至 `TASK-P3-018` 已验收，外部生产服务仍受 GAP |
| P4 多村运营、财务、佣金及教师虚拟币 | `DONE` | `TASK-P4-001` 至 `TASK-P4-011` 全部验收通过；真实支付和外部生产服务继续受 GAP |
| P5 广汽汽车、积分和文旅业务 | `DONE`（当前交付范围） | `TASK-P5-001` 车型目录、`TASK-P5-002` 线索、`TASK-P5-003` 活动/统计/导出、`TASK-P5-005` 文旅内容、`TASK-P5-007` 政务、`TASK-P5-008` 消息公告、`TASK-P5-009` 营销分享、`TASK-P5-010` 统计投影、`P5-011` 页面与边界页及 `P5-012` 当前范围验收完成；`P5-004/006` 暂留空，GAP 未关闭 |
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

### 3.1 P5 任务进度

| 任务 | 状态 | 实际证据 |
|---|---|---|
| `TASK-P5-001` 广汽品牌、车型、图片、颜色/版本、价格来源与搜索 | `DONE` | 新增 `cloud-dongshi-automobile`、V32 六张表、`GAC_ADMIN` 角色、公开搜索/详情与管理维护接口、`AutomobileIntegrationTest` 4 项、真实 API 上下架/价格来源/图片 URL 验收 |
| `TASK-P5-002` 咨询、试驾意向、客户线索、人工分配、跟进和提醒配置 | `DONE` | V33 五张表、手机号加密存储、同一用户线索归并但咨询/试驾独立、`REQUESTED` 非确认状态、人工分配/跟进审计、提醒默认禁用且不自动发送；当前 `AutomobileIntegrationTest` 10 项中的 P5-002 4 项、真实 API 验收 |
| `TASK-P5-003` 活动报名边界、角色导出和转化统计 | `DONE` | V34 五张表、版本化规则 JSON、`SUBMITTED` 报名快照、公开车型 `modelId`、`GAC_CONVERSION_FACTOR_V1` 只读事实、5 类受权 XLSX 导出与任务/审计；完整 tests 105（API 95）、MySQL 8.4 V1-V34 和真实 API/403 验收 |
| `TASK-P5-005` 文旅分类、内容版本、人工审核与发布 | `DONE` | 新增 `cloud-dongshi-tourism`、V35 四张表、六类预置分类、`tourism:read/manage/village:manage/review`、公共内容送审、村级负责人直接发布、跨村拒绝、平台监督下架/整改重发和有效期隐藏；完整 tests 109（API 99）、MySQL V1-V35 和真实 API 验收 |
| `TASK-P5-007` 政务栏目配置与独立页面 | `DONE` | V36 政务栏目表、`government:read/manage`、不预置栏目、信息/外跳模式与安全 URL、固定 `handlingAvailable=false`；管理端配置页和小程序独立政务页/首页入口；完整 tests 112（API 102）、真实 API、1440/390 浏览器和小程序 7 项测试通过 |
| `TASK-P5-008` 站内消息、公告、未读与订阅投递 | `DONE` | V37 四张表、平台/村级/广汽公告范围、公告与业务消息聚合、订单消息端口、任务租约订阅发送、默认 disabled、失败/人工重试；管理端三工作台公告/投递页与小程序消息中心；完整 tests 115（API 105）、真实 API/浏览器和小程序 9 项测试通过 |
| `TASK-P5-009` 营销分享、访问与订单归因 | `DONE` | V38 `share_link`、`share_visit`、`share_order_attribution`；唯一分享码、匿名/登录访问、真实订单事务归因、`share:read` 村庄范围查询；完整 tests 118（API 108）、MySQL 8.4 V1-V38、S3Mock、HTTP 权限和跨村拒绝通过；页面已在 P5-011 完成 |
| `TASK-P5-010` 版本化指标口径与可重建统计投影 | `DONE` | V39 `metric_definition`、`analytics_projection`；`CORE_FACT_V1` 12 个来源事实口径、平台/村级/广汽权限过滤、MySQL 只读投影查询和平台受权重建；完整 tests 120（API 110）、MySQL 8.4 V1-V39、S3Mock、重建幂等与 HTTP 401/403 通过；页面已在 P5-011 完成 |
| `TASK-P5-011` 广汽/文旅/消息/分享/统计页面 | `DONE`（当前范围） | 非阻塞管理端/小程序页面与 `GAP-013/017` 边界页完成；管理端 13 项测试/构建、小程序 11 项测试/typecheck、82 次桌面/移动真实 API 浏览器巡检通过；积分自动能力与外部采集按用户要求暂留空，未伪造能力 |
| `TASK-P5-012` 阶段验收 | `DONE`（当前范围） | 后端 24 套件 122 项（API 112）、MySQL 8.4 V1-V39、S3Mock、管理端/小程序/Python、38 项真实 API 和 82 次浏览器检查通过；修复未知路由/缺失请求头/错误方法 500 缺陷；`GAP-013/017` 和 P5-004/006 不关闭、不视为已完成业务 |

## 4. 当前正在进行的阶段任务

当前 P5 已按用户确认的“阻塞问题暂留空、先完成阶段”口径完成当前范围：`TASK-P5-001` 至 `TASK-P5-003`、`TASK-P5-005`、`TASK-P5-007` 至 `TASK-P5-012` 当前范围完成。`TASK-P5-004/006` 继续留空并保持 `BLOCKED`，页面没有通过假数据开放积分自动规则或外部采集能力，`GAP-013/017` 保持开放。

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

- P5 当前范围已完成；`TASK-P5-004` 积分自动能力和 `TASK-P5-006` 外部采集仍分别受 `GAP-013/017` 限制，当前没有新的无阻塞 P5 页面任务。
- 下一规划阶段为 P6；本轮不自动开始，需等待用户明确指示，且开始前必须重新核对 `GAP-014` 与 AI 外部边界。
- P5 后续任务必须按 `AGENTS.md` 和 `DEVELOPMENT_PLAN.md` 读取对应任务与正式文档，不得把未确认的广汽/积分/文旅规则写成默认需求。

### 4.5 P5-001 已完成内容

- 新增独立 Maven 模块 `cloud-dongshi-automobile`，拥有 `automobile_brand`、`automobile_model`、`automobile_model_image`、`automobile_model_color`、`automobile_model_version`、`automobile_price_source` 六张表；V32 同时新增 `automobile:read/manage` 权限和标准角色 `GAC_ADMIN`，平台管理员仅补充 `automobile:read`。
- 公共匿名 API 支持已启用品牌、已上架分类、关键词/品牌/分类分页搜索和车型详情；仅 `ON_SHELF` 且品牌 `ACTIVE` 的车型对外可见，图片返回受控短时 URL。
- 管理 API 支持 GAC 品牌、车型、图片、颜色、版本、指导价/经销商报价价格来源维护、价格历史查询、上架和下架；品牌组固定为 `GAC`，价格必须包含来源和时间，价格记录只追加不覆盖，下架不删除图片/颜色/版本/价格关联。
- 真实 API 验证：车型新建为 DRAFT，上传图片后公开 URL 返回 200，颜色/版本/两条价格来源保存成功；上架后公开搜索 total=1 且返回图片和最新价格；下架后公开搜索 total=0，管理端详情仍保留 1 张图片、1 个颜色、1 个版本和 2 条价格历史。临时 GAC 管理员与验收数据已清理。

### 4.6 P5-002 已完成内容

- V33 新增 `automobile_lead`、`automobile_consultation`、`automobile_test_drive`、`automobile_lead_follow_up`、`automobile_reminder_config`；线索按用户唯一归并，咨询/试驾每次独立编号并保留车型/品牌和联系人快照。
- 手机号采用 `PhoneCryptoService` 加密、HMAC 哈希和后四位存储；公开响应不返回完整手机号，管理端授权接口解密展示联系信息并记录线索详情查看审计，手机号不写入日志。
- 用户接口提供咨询与试驾意向提交；试驾意向状态固定 `REQUESTED`，不提供确认预约接口，意向时间段为文本，具体时间地点由工作人员后续联系确认。
- 管理端提供线索分页/过滤/详情、咨询/试驾分页、人工分配/重新分配和人工跟进；被分配人必须启用且具有 `gac:access`；不实现自动分配。
- 提醒配置初始禁用且小时数为空，启用时必须显式配置正整数小时；`automaticDispatch` 固定 `false`，不自动发送提醒。
- 真实 API 验证：两次咨询和一次试驾意向归并到同一线索但记录独立，试驾状态 `REQUESTED`；管理端线索列表 total=1、咨询/试驾列表各 1 条，线索详情返回 2 次咨询、1 次试驾和 1 条跟进；人工分配成功、无 GAC 权限分配返回 409，提醒启用缺少小时数返回 400；临时账号和数据已清理。

### 4.7 P5-003 已完成内容

- V34 新增 `automobile_campaign`、`automobile_campaign_version`、`automobile_campaign_registration`、`automobile_model_view`、`automobile_export_task`；新增 `automobile:report:export`，只授予 `GAC_ADMIN`，平台管理员仍只有 `automobile:read`。
- 活动规则为版本化 JSON 对象；草稿每次更新追加版本，发布/下架不改写历史；报名只在活动已发布且当前版本开放报名时接受，固定保存 `SUBMITTED`、规则版本和 JSON 快照，不判定资格、积分、名额或预约确认。
- 公开车型列表与详情返回数值 `modelId`；每次成功访问公开车型详情追加一条原始浏览事实，不保存访客身份。
- 转化统计版本为 `GAC_CONVERSION_FACTOR_V1`，返回浏览、咨询、试驾意向数量与三类转化率，并公开指标定义、来源表和 `null` 除零口径；未关联车型咨询计入总计但不进入车型明细。
- 报表导出支持 `LEADS`、`CONSULTATIONS`、`TEST_DRIVES`、`CAMPAIGN_REGISTRATIONS`、`CONVERSION`；每次即时生成 XLSX、写导出任务和审计，不持久化文件。平台只读账号和普通用户导出均 403。
- 修复咨询、试驾、线索、活动版本和活动报名插入时未显式写 UTC 时间的问题，确保统计窗口和导出范围稳定。
- 真实 API 验证：活动 v1→v2，报名绑定 v2 且 `SUBMITTED`；浏览 2、咨询 1、试驾意向 1，比率 0.5/0.5/1.0；GAC 导出 XLSX 200（4,854 字节），平台导出 403、普通用户统计 403；临时账号、会话、业务数据、浏览事实和导出任务已清理，审计按追加规则保留。

### 4.8 P5-005 已完成内容

- 新增独立 Maven 模块 `cloud-dongshi-tourism` 和 V35 四张表：分类、内容聚合、不可覆盖版本、追加式审核/发布/下架记录；预置 PRD 六个正式文旅分类。
- 权限拆分为 `tourism:read`、`tourism:manage`、`tourism:village:manage`、`tourism:review`；平台公共内容须人工审核后发布，平台不能代当前村级负责人写入村级内容。
- 村级内容仅在本村启用、权限和当前有效负责人授权均满足时可创建、修改并直接发布，符合 PRD 无需事前审批；跨村读写由 Java 拒绝。
- 平台可在发布后监督下架并记录原因，公开端立即隐藏；平台下架后的村级内容不能由村级账号自行重发，必须追加修正版本并经平台审核后重新发布。
- 每次更新追加 revision，旧发布版在新版真正发布前继续公开；发布、下架和过期均不删除历史和版本；有效期结束后公开查询自动隐藏，不硬编码普通景点复核周期。
- 分类响应返回数值 `categoryId`，内容创建无需前端查询数据库。
- 村级发布事实写入 `tourism_review`，消息通知归后续 `TASK-P5-008`；P5-005 不实现外部采集、来源许可、候选去重、AI 自动发布或商品采集，`GAP-017` 保持开放。
- 真实 API：公共内容 v1 审核发布后更新 v2 仍公开 v1，v2 审核发布后切换；村级负责人直接发布 v1 成功、平台代发 403；平台下架后公开 404、村级自行重发 403，修正 v2 经平台审核后重新发布；临时数据已清理。

### 4.9 P5-007 已完成内容

- V36 新增独立 `government_service_column`，不写入 `sys_config` 白名单；不预置具体栏目，避免把未确认栏目清单写成业务规则。
- 新增 `government:read/manage` 并补入已存在的平台管理员标准角色；公开查询匿名只返回启用栏目，管理查询和写入必须由 Java 授权。
- 支持 `INFORMATION` 与 `EXTERNAL_REDIRECT` 两种互斥模式；外部地址只接受无用户信息的 http/https 绝对地址，来源名称、责任主体和跳转提示必填。
- 所有响应固定 `handlingAvailable=false`，不存在申请、提交办理或受理状态接口；页面只展示公开信息或外部入口。
- 管理端新增 `/platform/government-columns`，支持列表、空状态、新建、编辑、排序和启停；无管理权限按钮禁用且后端 403。
- 小程序新增独立 `pages/government/index`，首页保留入口；外部入口先展示提示、来源和责任主体。业务域名和 web-view 对接未确认，当前确认后复制外部链接，不宣称真实外跳已接通。
- 真实 API：初始公开 0 项；信息栏目启用可见，外部栏目草稿不可见，启用后公开排序正确；非法 `javascript:` 地址 400；详情返回来源、责任主体、跳转提示且 `handlingAvailable=false`；临时账号、栏目授权和数据已清理。
- 管理端 1440px/390px 浏览器访问配置页无接口失败、页面错误或页面级横向溢出；小程序服务逻辑测试确认标签和提示不暗示在线办理。微信开发者工具真实设备交互仍需人工 GUI 验收。

### 4.10 P5-008 已完成内容

- V37 新增 `announcement`、`announcement_read`、`user_message`、`subscription_message_delivery`，公告、站内业务消息与外部订阅送达历史分离。
- 平台可发布全平台或指定村公告，村级负责人仅可发布本村公告，广汽管理员仅可发布广汽业务公告；发布主体名称保存快照，管理列表按角色/Data Scope 过滤，平台监督可下架全部公告。
- 公告发布后不可修改或删除；公开查询按 `GENERAL/AUTOMOBILE` 场景及当前村庄过滤，杜绝把广汽公告或别村公告混入普通范围。
- 消息中心聚合当前用户业务消息与可见公告，提供未读数、幂等已读和内部详情路径；订单创建已接入 `UserMessageService` 生成真实站内消息，同一业务事实按用户唯一。
- 订阅发送复用既有异步任务租约。默认 `app.notification.provider=disabled`，保留 `CHANNEL_DISABLED` 失败记录；`sandbox` 仅用于测试且 `productionEnabled=false`；自动重试达到上限后保留失败，人工重试创建新幂等任务并保留总尝试数。
- 管理端平台/村级/广汽工作台新增公告管理，平台额外提供订阅渠道状态、投递失败列表和人工重试；小程序新增消息中心与首页入口。
- 真实 API：平台/村级/广汽公告范围公开结果 1/3/1；用户消息中心 3 条未读，标记已读后 2 条，错误场景标记公告 404；平台监督下架广汽公告后公开归零；默认渠道 disabled 且生产关闭；临时数据已清理。
- 管理端 1440px/390px 消息公告与投递页无接口失败、页面错误或页面级横向溢出；小程序 9 项测试/typecheck 通过。

### 4.11 P5-009 已完成内容

- V38 新增 `share_link`、`share_visit`、`share_order_attribution` 和 `share:read`；分享码数据库唯一，访问和订单归因分表保存，归因表以订单号唯一，不允许覆盖已有来源。
- PRD 仅确认商品详情分享入口，因此静态目标解析只开放 `PRODUCT`，并通过 `ShareTargetResolver` 公开端口由商品模块校验当前公开状态；草稿、下架或不存在的商品不能生成分享码、解析访问或写入订单归因。
- 登录用户可创建分享码并停用本人链接；公开解析和访问追加支持匿名与登录用户。访问只写 `share_visit`，不创建订单、不更新归因；来源标记按输入文本记录，不预设未确认渠道枚举。
- 订单创建请求新增可选 `shareCode`，只在真实订单创建事务内调用 `ShareService`：分享必须有效、属于订单村庄且目标商品在当前订单中；无效、停用、跨村或目标不匹配会拒绝并使订单和库存预留整体回滚，幂等重放不重复归因或改写首次来源。
- 管理查询 `GET /api/v1/admin/shares` 和详情按 `share:read` + 村庄 Data Scope 过滤；平台可查看全部，村级负责人仅可查看授权村庄，跨村详情和显式跨村过滤返回 403。P5-009 不新增前端页面，管理端分享页已在 P5-011 完成；当前不提供分享导出。
- 不开发多级分销、分享奖励、自动佣金、Cookie/设备长期跟踪或未经确认的归因窗口；真实 API 冒烟确认公开解析/访问路由匿名可达且无效分享码返回 `COMMON_404`，管理查询未登录返回 `COMMON_401`。
- 后端在独立 MySQL 8.4 临时库与 S3Mock 上完整 `verify`：23 个 Maven 模块、23 个测试套件、118 项测试、0 失败、0 错误、0 跳过，API 108 项全部通过；V1-V38 迁移成功。`ShareAttributionIntegrationTest` 3 项覆盖分享码唯一、访问不产生成交、HTTP 鉴权、订单事务归因/幂等、无效/停用/不匹配拒绝和跨村数据范围。
- 预览库 `cloud_dongshi` 已升级到 V38，后端 `8080` 健康检查 `UP`；管理端 11 项 Node 测试/生产构建、小程序 9 项测试/typecheck 和 Python 1 项测试继续通过。OpenAPI 升级到 `0.37.0`，当前 191 个路径、224 个操作、349 个 schema，引用和 operationId 无缺失/重复。

### 4.12 P5-010 已完成内容

- V39 新增 `metric_definition`、`analytics_projection` 和 `analytics:read`、`analytics:automobile:read`、`analytics:rebuild`；`CORE_FACT_V1` 登记 12 个来源事实指标，覆盖订单、支付、物流、广汽、消息和分享，不把未确认经营 KPI、成交转化、结算或会计结论写成默认口径。
- 日投影按指标版本、UTC 业务日、平台/广汽/村庄范围唯一保存聚合值、样本数、来源最大编号和 SHA-256 摘要；普通查询只读 `analytics_projection`，分别按 `analytics:read`/`analytics:automobile:read` 和村庄 Data Scope 过滤，平台指标仅平台数据范围可见。
- `POST /api/v1/admin/analytics/rebuild` 仅具备 `analytics:rebuild` 的平台账号可调用；事务内锁定口径版本、替换目标日期范围并从来源事实重新聚合，源业务表始终只读，重建写审计且重复执行幂等。
- 真实环境冒烟：未登录 `GET /api/v1/admin/analytics/definitions` 返回 `COMMON_401`，后端健康检查 `UP`，预览库 `cloud_dongshi` 已升级到 V39；未写入验收业务数据。
- 后端在独立 MySQL 8.4 临时库与 S3Mock 上完整 `verify`：23 个 Maven 模块、24 个测试套件、120 项测试、0 失败、0 错误、0 跳过，API 110 项全部通过；`AnalyticsProjectionIntegrationTest` 2 项覆盖 12 来源事实、16 条日投影、重建幂等、查询不扫描源表、权限/跨村拒绝和 HTTP 401/403。
- OpenAPI 升级到 `0.38.0`，当前 195 个路径、228 个操作、360 个 schema，引用和 operationId 无缺失/重复。P5-010 不新增页面，管理端/小程序/Python 回归保持通过。

### 4.13 P5-011 非阻塞页面已完成内容

- 管理端新增广汽工作台、平台/村级文旅内容、平台/村级/广汽统计、平台/村级分享页和对应权限菜单；广汽车型/线索/活动/导出、文旅版本/审核/发布、统计投影/重启和分享访问/归因均读取真实 Java API。
- 平台广汽监督写按钮在 `automobile:read` 下禁用；`GAC_ADMIN` 仍需有效 `org_data_scope`，仅有角色无范围时后端返回 `403`。
- 管理端新增 `/platform/tourism-collection-boundary` 与 `/gac/points-boundary` 边界页，分别展示 `GAP-017`、`GAP-013`，不提供来源登记、抓取、候选生成、积分发放或积分调整入口。
- 小程序新增车型列表/详情/活动、文旅列表/详情、分享落地和商品分享入口，接入首页与 `app.json`；`REQUESTED`、`SUBMITTED` 仅作为意向/提交状态展示，不误写为确认、成交或资格通过。
- 管理端 13 项测试与生产构建、小程序 11 项测试与 TypeScript 检查通过；阶段收口后在 1440×900/390×844 下检查 P0-P5 已完成页面共 82 次路由，无 API 4xx/5xx、无页面级横向溢出、无页面错误；GAC 真实创建品牌/车型/图片/价格/上架、平台文旅送审/审核/发布、统计重建和分享详情已验证。
- 修复广汽转化统计页 `ElStatistic.value` 收到格式化字符串导致的 Vue 属性告警；验收临时账号、车型、文旅、分享、上传会话、S3 对象和测试投影已清理，审计保留。小程序微信开发者工具真实 GUI 交互仍需后续人工验收。
- P5-012 阶段验收：后端 24 套件 122 项（API 112）、38 项真实 API、82 次浏览器检查通过；同时修复未知路由、缺失必填请求头和错误 HTTP 方法落入 500 的协议缺陷。完整报告见 `docs/测试p0-p5已完成部分测试报告.md`。

## 5. 未开始任务

- P5：当前交付范围已完成，`TASK-P5-004`、`TASK-P5-006` 按用户要求留空并保持 `BLOCKED`。
- P6：`TASK-P6-001` 至 `TASK-P6-010` 全部 `TODO`。
- P7：`TASK-P7-005`、`TASK-P7-006`、`TASK-P7-007` 为 `BLOCKED`，其余 P7 任务为 `TODO`。

## 6. 阻塞任务

当前没有阻断技术基线开发的 GAP。以下任务受特定边界阻断或限制：

| 任务 | 状态 | 阻断或限制 |
|---|---|---|
| `TASK-P5-004` 积分自动边界 | `BLOCKED` | 自动获取、抵扣、适用车型和上限受 `GAP-013`；用户明确本轮暂留空，不关闭 GAP |
| `TASK-P5-006` 外部采集 | `BLOCKED` | 来源、许可和复核受 `GAP-017`；用户明确本轮暂留空，不关闭 GAP |
| `TASK-P7-005` 性能容量 | `BLOCKED` | 性能、容量和阈值目标受 `GAP-019` |
| `TASK-P7-006` 安全隐私 | `BLOCKED` | 隐私保留和脱敏口径受 `GAP-023` |
| `TASK-P7-007` 备份恢复 | `BLOCKED` | RPO/RTO 和保留目标受 `GAP-019` |

`TASK-P7-012` 上线评审仍为 `TODO`；生产阻断 GAP 未关闭或未明确禁用对应功能前不得通过验收。

真实支付、真实 AI、真实物流和其他外部服务当前保持测试或禁用状态，不构成开发阻断，但会阻断生产上线。

## 7. 当前代码状态

### 7.1 Git

- 当前分支：`p5已完成`
- 本地 HEAD：`852f8aa feat: complete P5 delivery and regression fixes`
- 远端跟踪：`origin/p5已完成`
- 当前分支与远端跟踪分支已同步，P5 交付提交已经推送远端。
- 暂存区：无修改。
- 用户本机未提交修改：`project.config.json`。
- 本轮跨对话交接文档持久化修改：`AGENTS.md`、`HANDOFF.md`、`DOCUMENT_INDEX.md`、`PROJECT_OVERVIEW.md`、`DEVELOPMENT_PROGRESS.md`、`REQUIREMENT_GAPS.md`、`TECHNICAL_DECISIONS.md`、`docs/测试p0-p5已完成部分测试报告.md`、`docs/development/技术栈.md`、`docs/development/P5开发与验收说明.md`、`docs/development/系统总体架构.md`、`docs/development/开发启动文档.md`、`docs/development/前端架构设计.md`、`docs/development/后端架构设计.md`、`docs/development/数据库设计文档.md`、`frontend/admin-web/README.md`、`backend/java/README.md`、`database/migrations/README.md`、`miniprogram/consumer/README.md`、`services/ai-service/README.md`。
- P5 代码、迁移、测试、OpenAPI 和验收文档已包含在 `852f8aa` 提交中。
- `project.config.json` 修改内容为小程序 AppID 和格式化改动，属于用户本机配置，不得暂存、提交、覆盖或回退。
- 不得自动处理其他分支。`main` 当前跟踪状态与 `origin/main` 存在领先和落后，未经用户授权不得自动合并、重置或强推。

### 7.2 实际工程与代码

- Java Maven Reactor：23 个项目，包括父聚合模块、公共、安全、模块聚合、基础设施、API 和 17 个业务/支撑子模块。
- 实际 Java 子模块：identity、organization、village、system、audit、task、product、inventory、order、payment、aftersale、logistics、review、teacher-wallet、finance、automobile、tourism。
- 尚未创建的规划模块：points、ai。
- 源码统计：Java 主代码 391 个文件、测试 24 个文件、Controller 67 个；管理端 51 个 Vue 页面/组件文件；小程序 14 个已登记页面。
- Flyway：V1-V39。
- 数据库：V1-V39 共创建 109 张表；points、ai、授权采集和通用发件箱表尚未创建。
- OpenAPI：`0.38.0`，195 个路径，228 个操作，360 个 schema。
- 管理端：已有基础页面、P4 财务/虚拟币/对账/经营看板、配置边界页、P5-007 政务栏目页、P5-008 平台/村级/广汽公告与平台投递页，以及 P5-011 广汽/文旅/统计/分享页面和 `GAP-013/017` 边界页；积分与外部采集仍无业务页。
- 小程序：已有启动/首页入口、消息中心、政务服务、广汽车型/详情/活动、文旅列表/详情、商品分享、商品、购物车、订单、物流和售后页面，以及请求、会话、幂等和上传服务。
- Python AI：当前只有 `app/main.py` 健康接口、健康 Schema 和 1 项测试。
- 部署：尚未创建 `deploy/` 下的 Docker Compose 等生产编排文件。

## 8. 最近成果

最近 8 个提交形成了 P4-001 至 P4-008 的纵向交付；`b512863` 提交了 P4-009 至 P4-011 与售后修复；`852f8aa` 提交并推送了 P5-001 至 P5-003、P5-005、P5-007 至 P5-012 当前交付和 P0-P5 回归修复：

```text
852f8aa feat: complete P5 delivery and regression fixes
b512863 feat: complete P4 operations and finance delivery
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
- `automobile`
- `village`
- `payment`
- `task`
- `product`
- `identity` 和 `organization` 的受权目录能力
- `frontend/admin-web` 的组织、村庄负责人、工作台切换和 P4-009 四个领域模块
- `frontend/admin-web/src/modules/system` 的配置边界页
- `backend/java/cloud-dongshi-api` 的统一参数异常处理和认证/验收回归测试
- `system` 模块的配置白名单、边界视图与 `GET /api/v1/admin/config-boundaries`
- `automobile` 模块的品牌/车型/价格来源、咨询/试驾/线索、版本化活动/报名、车型浏览事实、转化统计、受权 XLSX 导出、GAC 权限与 V32-V34 迁移
- `tourism` 模块的文旅分类/内容/版本/审核/发布、政务栏目配置/公开查询与 V35-V36 迁移
- `system` 模块的公告、公告已读、用户业务消息、消息中心、订阅投递、任务处理器与 V37 迁移
- `system` 分享子域的唯一分享码、访问事实、订单归因和 `share:read` 数据范围查询，以及 V38 迁移
- `system` 统计子域的版本化指标口径、日投影、权限过滤、平台受权重建和 V39 迁移
- `common`/`api` 的协议异常统一处理：未知路由 404、缺失请求头 400、错误 HTTP 方法 405
- `product` 的 `ShareTargetResolver` 公开商品目标解析
- `order` 订单创建向 `UserMessageService` 写入真实站内业务消息，并在真实订单事务内接入分享订单归因
- `frontend/admin-web/src/modules/government` 的政务栏目配置、空状态、启停与响应式表格
- `frontend/admin-web/src/modules/messages` 的平台/村级/广汽公告管理、渠道状态和投递重试
- `frontend/admin-web/src/modules/automobile`、`tourism`、`analytics`、`shares` 的 P5 页面和 `GAP-013/017` 边界页
- `miniprogram/consumer/miniprogram/pages/government` 的独立政务服务页、来源/主体展示和外部跳转提示
- `miniprogram/consumer/miniprogram/pages/messages` 的消息中心、未读状态和已读操作
- 小程序 `automobile`、`automobile-detail`、`automobile-campaign`、`tourism`、`tourism-detail`、`share` 页面及对应服务
- `infrastructure` 的本地 S3Mock 桶自动初始化、售后凭证文件归属绑定和 `file:read` 权限回填
- `frontend/admin-web/src/views/AftersaleAdminView.vue` 的凭证图片/视频预览
- 小程序 `services/upload.ts` 与售后页的 MIME 识别和上传错误提示
- `frontend/admin-web/vite.config.ts` 的生产分块优先级
- `backend/java/cloud-dongshi-security` 与 `identity` 的访问令牌会话校验

## 9. 测试与运行情况

### 9.1 当前验证基线

| 检查 | 结果 |
|---|---|
| 管理端 Node 测试 | 13 项通过 |
| 管理端 TypeScript + Vite 生产构建 | 通过；Element Plus 供应商块约 892 KB，保留真实体积警告 |
| 小程序 Node 测试 | 11 项通过 |
| 小程序 TypeScript 检查 | 通过 |
| Python AI Pytest | 1 项通过 |
| 后端完整 `verify`（MySQL 8.4 + S3Mock） | 23 个模块成功；24 个套件、122 项、0 跳过、0 失败；API 112 项通过 |
| 配置边界真实 API | 已确认项 3、未确认边界 11、外部准备 5；未确认键写入 409、未知键与非法值 400 |
| 配置边界浏览器 | 运费、物流、积分、教师虚拟币、支付结算五个分页在 1440px 与 390px 无接口失败、页面错误或页面级横向溢出 |
| P4 真实 API 验收 | Sandbox 日对账重放同批次；XLSX 导出 2 工作表 6 行；临时负责人 `OPERATIONS`/平台监督 `SUPERVISION` 范围与撤销后 403；配置边界对象存储 `CONFIGURED_TEST_ONLY` 且生产关闭；真实支付 `realPaymentEnabled=false` |
| P4 浏览器验收 | 教师虚拟币、财务与佣金、支付退款对账、村级经营看板、配置边界五路由在 1440px 与 390px 无接口失败、页面错误或页面级横向溢出 |
| 售后凭证上传与互通 | 删除 S3Mock 桶后首次上传自动建桶；预签名 PUT 200、确认 `CLEAN/ACTIVE`、下载 200；V31 已应用；村级负责人 `file:read` 可取本村凭证；管理端售后详情真实图片加载（S3 200） |
| P5-001 广汽目录真实 API | GAC 管理员上传车型图片 200；品牌组固定 GAC；车型 DRAFT → 图片/颜色/版本/指导价/经销商报价（含来源和时间）→ 上架公开搜索 total=1（图片 URL 200、2 条价格）→ 下架公开 total=0，管理端仍保留图片/颜色/版本/2 条价格历史 |
| P5-002 咨询/试驾/线索真实 API | 同一用户两次咨询+一次试驾意向归并同一线索但记录独立；试驾 `REQUESTED` 非确认；管理端线索/咨询/试驾列表、详情、人工分配、跟进和提醒配置通过；无 GAC 权限分配 409、提醒缺小时 400 |
| P5-003 活动/统计/导出真实 API | 公开车型返回 `modelId`；活动规则 v1→v2，报名绑定 v2 且 `SUBMITTED`；浏览 2、咨询 1、试驾意向 1，比率 0.5/0.5/1.0；GAC 导出 XLSX 200，平台只读和普通用户拒绝 |
| P5-005 文旅内容真实 API | 六分类返回 `categoryId`；公共内容未发布 404，v1 审核发布后更新 v2 仍公开 v1，v2 审核发布后切换；村级负责人直接发布 v1，平台代发 403；平台下架后公开 404、村级自行重发 403，修正 v2 经平台审核后重新发布 |
| P5-007 政务栏目真实 API/浏览器 | 初始公开 0；信息栏目启用可见、外部草稿不可见、启用后排序正确；`javascript:` URL 返回 400；详情含来源/责任主体/跳转提示且 `handlingAvailable=false`；1440px/390px 管理页无接口失败和页面级横向溢出 |
| P5-008 消息公告真实 API/浏览器 | 平台/村级/广汽公告公开范围 1/3/1；消息中心 3 条未读，已读后 2 条，错误场景 404；监督下架后广汽公开归零；渠道 `disabled` 且生产关闭；1440px/390px 公告与投递页通过 |
| P5-009 分享与归因真实 API/集成回归 | 匿名解析/访问路由可达；未登录管理查询 401；3 项集成测试覆盖唯一分享码、访问不计成交、真实订单归因、幂等不覆盖、无效/停用/跨村/目标不匹配拒绝和管理查询数据范围 |
| P5-010 统计投影真实环境/集成回归 | 未登录统计口径接口返回 401；2 项集成测试覆盖 12 类来源事实、16 条日投影、重建幂等、查询不扫描源表、平台/村级/广汽权限和跨村拒绝 |
| P5-011/P5-012 当前范围验收 | 管理端 13 项/构建、小程序 11 项/typecheck、后端 24 套件 122 项（API 112）、38 项真实 API 和 82 次桌面/移动浏览器路由检查通过；未知路由 404、缺失请求头 400、错误方法 405 回归通过 |
| 本地运行环境（2026-12-27 16:41） | Java `8080` PID 16452、管理端 `5173`、Python AI `8000` 均运行；MySQL `13306` 为 V39、Redis `6379` 和 S3Mock `9090` 正常 |
| 后端健康接口 | `GET /api/v1/system/health` 返回 `UP` |
| 管理端页面入口 | `http://127.0.0.1:5173` 返回 HTTP 200 |
| 真实环境 API | P0-P5 回归 38/38 通过，包含公开接口、四角色登录、平台/村级/广汽范围和协议边界 |
| 浏览器真实环境 | 平台 24、广汽 5、村级 12 路由在 1440×900/390×844 共 82 次检查，0 问题；无 API 4xx/5xx、页面错误或横向溢出 |
| 登录与退出回归 | 第二管理员登录、错误密码清理令牌、退出失效、同浏览器账号切换通过；无持续转圈 |

### 9.2 当前代码的后端测试报告

本轮 P5-012/P0-P5 独立 MySQL 8.4 临时库与 S3Mock 上的 `mvn verify` 结果：

- 23 个 Maven 模块全部成功；24 个测试套件，共 122 项。
- 0 失败，0 错误，API 112 项。
- 0 项跳过；MySQL 条件测试和 S3Mock 测试全部执行。
- `AdminAuthIntegrationTest` 5 项通过，新增未知路由 404、缺失请求头 400、错误方法 405 回归。
- `AsyncTaskIntegrationTest` 7 项全部通过。
- `AutomobileIntegrationTest` 10 项、`TourismIntegrationTest` 4 项、`GovernmentServiceIntegrationTest` 3 项、`MessageAnnouncementIntegrationTest` 3 项、`ShareAttributionIntegrationTest` 3 项、`AnalyticsProjectionIntegrationTest` 2 项全部通过；统计专测覆盖来源事实聚合、版本化日投影、重建幂等/审计、查询不扫描源表、角色和村庄范围拒绝。

本轮完成 P5 当前范围收口与 `TASK-P5-012` 阶段验收：管理端和小程序已接入广汽、文旅、统计、分享真实 API，平台/村级/广汽权限与 Data Scope、移动端、空状态、拒绝状态和 P0-P5 回归已核对；积分自动规则与授权采集按用户要求暂留空。P5-001 证据见 [P5开发与验收说明.md](docs/development/P5开发与验收说明.md) 第 1-7 节，P5-002/003/005/007/008/009/010 分别见第 8/9/10/11/12/13/14 节，P5-011/012 见第 15/16 节；完整回归见 `docs/测试p0-p5已完成部分测试报告.md`。

售后上传修复补充验证：S3Mock 重启缺桶时由本地存储适配器自动建桶；微信开发者工具日志进一步确认小程序 `readFile` 后的 `instanceof ArrayBuffer` 判断在跨上下文/视图对象下误拒绝，已改为兼容 `ArrayBuffer`/`ArrayBufferView` 并复制当前上下文缓冲区；新增 V31 后售后凭证可绑定可信村庄/组织并由村级负责人按 Data Scope 读取；管理端售后详情已能预览小程序上传的图片。详见 `docs/development/P3安全与一致性修复说明.md` 第 26 节。

### 9.3 尚需环境化复验

- 小程序在微信开发者工具中的真实媒体选择和上传交互仍需人工 GUI 验收。
- 真实微信支付、真实渠道对账、快递鸟生产、短信、对象存储和 AI 供应商未启用，不能将这些标为已验证。
- Redis 业务接入、备份恢复、性能压测和 Docker Compose 从零部署尚未进入 P7。

## 10. 已知问题与技术风险

1. P5 当前已交付范围已完成并通过阶段验收；`TASK-P5-004` 积分和 `TASK-P5-006` 外部采集按用户要求暂留空并保持 `BLOCKED`，`GAP-013/017` 未关闭。P6、P7 尚未开始，项目仍不具备生产上线条件。
2. 真实微信支付和真实渠道对账受 `GAP-006`，当前只支持 Sandbox 或禁用配置。
3. 佣金自动舍入、手续费、冲正、跨月和自动结算受 `GAP-007`。
4. 教师虚拟币审批阈值、异常大额、Excel 格式和最终报表维度受 `GAP-011`。
5. 真实 AI、物流、短信、对象存储和密钥管理受 `GAP-014/015`，生产启用前需外部准入。
6. 性能容量、RPO/RTO、安全测评和备份恢复目标受 `GAP-019`。
7. 正式财务口径受 `GAP-021`，隐私和保留受 `GAP-023`，品牌素材和真实域名备案受 `GAP-024`。
8. 历史运行检查保留两项非阻断警告：旧迁移的 MySQL 整数显示宽度提示、Flyway 与当前 H2 版本的兼容提示。当前测试通过，但升级时需复核。
9. 管理端生产构建保留 Element Plus 供应商块体积警告。已通过 Vue 运行时优先分块消除生产循环依赖，未提高告警阈值掩饰体积。
10. `docs/development/开发启动文档.md` 和 `docs/development/系统总体架构.md` 保留历史起点段落，正文已明确标注“历史起点/不代表当前仓库”；当前状态以 `HANDOFF.md`、`DEVELOPMENT_PROGRESS.md` 和实时 Git 为准。
11. PRD 主文件位于项目目录之外且未纳入 Git；2026-12-27 本机审计确认文件存在且可读取（90,049 字节，1,250 个非空段落），无法访问时只能标记为外部基线未现场校验。
12. `backend/java/com/yunshangdongshi/infrastructure/idempotency` 是未跟踪的空目录，不含代码，不影响构建；本次不删除用户工作区内容。
13. `project.config.json` 有用户未提交本机配置，必须保留。
14. OpenAPI 仍缺少恢复审计中发现的 23 个既有认证、用户、文件、审计类操作，并含 1 个未被引用的空占位 schema `InventoryInventoryListResponsePlaceholder`；不影响本轮运行测试，但应在 `TASK-P7-001` 前核对并补齐/清理。
15. `GAP-016` 未关闭：广汽车型详细资料、自动分配、未跟进阈值、试驾时段、活动资格/名额/积分规则和正式指标口径仍待广汽提供；当前已建立通用车型目录、价格来源、咨询/试驾意向、人工跟进、版本化活动 JSON、事实统计和管理端/小程序通用页面，未导入真实车型数据或硬编码销售/资格规则，真实资料与自动规则仍需业务确认。
16. `GAP-017` 未关闭：文旅采集来源/许可、去重阈值、复核周期、活动、具体政务栏目清单和外部平台域名/对接方式未确认；V35 只实现人工文旅内容流转，V36 只提供空表配置、信息展示和外部入口提示；P5-011 只新增明确未开放边界页，采集业务页仍受阻断；P5-008 已具备站内消息能力，但村庄文旅发布后“通知学校”的接收角色/名单仍需业务确认，不擅自按角色群发；小程序外部入口当前复制链接，正式 web-view/域名对接仍需确认。
17. `GAP-015` 未关闭：微信订阅消息真实模板、业务域名、凭据和供应商准入未确认；当前默认 `disabled`，`sandbox` 仅测试且 `productionEnabled=false`，失败记录与站内历史保持独立。

## 11. 下一步

P5 当前交付范围已经完成，下一步规划上进入 P6；本轮不自动开始 P6，需等待用户明确指示。P5-004/006 仍按用户要求留空，`GAP-013/017` 不关闭；后续若规则补齐，应按新任务重新评估积分和外部采集，不得把本轮 P5 当前范围完成当作这些能力已获确认。
