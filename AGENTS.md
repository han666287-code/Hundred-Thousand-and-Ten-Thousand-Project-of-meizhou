# 云上东石项目开发指引

本文件是 Codex 在本仓库长期工作的入口规则。详细业务、技术、数据库、接口和阶段内容以 `HANDOFF.md`、`DOCUMENT_INDEX.md` 及索引中的正式文档为准。

## 1. 项目定位

- 项目名称：云上东石 V1.0。
- 项目目标：建设覆盖多村农产品交易、教师虚拟币、财务佣金、广汽展示咨询、平远文旅、AI 辅助和运营管理的一体化平台。
- 当前阶段：P5 当前交付范围已完成，`TASK-P5-001` 至 `TASK-P5-003`、`TASK-P5-005`、`TASK-P5-007` 至 `TASK-P5-012` 当前范围完成；`TASK-P5-004`、`TASK-P5-006` 按用户要求暂留空并保持 `BLOCKED`，`GAP-013/017` 未关闭；P6 尚未开始，项目尚未达到生产上线条件。
- 当前主分支工作状态以 `HANDOFF.md` 和实时 Git 检查为准，不得仅依据聊天记录判断进度。

## 2. 新对话首次恢复

开始任何开发或分析前，按以下顺序读取：

1. `AGENTS.md`
2. `HANDOFF.md`
3. `DOCUMENT_INDEX.md`
4. `DEVELOPMENT_PROGRESS.md`
5. `DEVELOPMENT_PLAN.md`
6. `REQUIREMENT_GAPS.md`
7. `DOCUMENT_INDEX.md` 指向的必要正式文档和实际代码

随后执行 `git status`、`git branch -vv`、`git log`，并核对当前分支、未提交修改、实际模块和测试。完成只读核对后先输出恢复报告，等待用户确认，不得直接开始业务开发。

## 3. 正式依据与冲突处理

- 业务规则主来源：已确认的《云上东石_V1.0_PRD修订确认版_2026-11-13.docx》及项目内已沉淀的业务规则。
- 技术路线：`docs/development/技术栈.md` 和 `TECHNICAL_DECISIONS.md`。
- 总体架构：`docs/development/系统总体架构.md`。
- 数据模型：`docs/development/数据库设计文档.md` 和 `database/migrations/`。
- API 事实：实际 Controller 与 `docs/api/openapi.yaml`。
- 阶段与任务：`docs/development/开发阶段规划.md`、`docs/development/开发任务清单.md`、`DEVELOPMENT_PLAN.md`。
- 缺口与待确认事项：`docs/development/需求缺口与待确认事项.md`、`REQUIREMENT_GAPS.md`。
- 当前真实进度：实际代码、测试、迁移、Git 状态和 `DEVELOPMENT_PROGRESS.md`。

出现文档冲突、资料缺失、报错原因不明、依赖不兼容或未确认业务规则时，立即暂停对应任务，记录来源、影响和候选处理方案，优先询问用户。不得在冲突文档中自行选择一个结论，也不得把建议写成已确认决策。

## 4. 已确认的架构与技术路线

统一采用：

> 前后端分离 + Java 模块化单体 + 独立 Python AI 服务。

- 管理端：Vue 3 + TypeScript + Vite + Element Plus + Vue Router + Pinia + Axios。
- 微信小程序：微信原生小程序 + TypeScript + WXML + WXSS。
- 核心后端：Java 25 + Spring Boot 4.2.x + MyBatis-Plus 3.5.x + Spring Security + Maven 3.9.x。
- AI 服务：Python 3.13 + FastAPI + Pydantic 2.x。
- 主数据库：MySQL 8.4 LTS + InnoDB，Flyway 管理迁移。
- 缓存和短期状态：Redis，不得成为订单、库存、余额、权限等最终事实源。
- 接口：RESTful API + OpenAPI。
- 测试：JUnit 6.1.3、Spring Boot Test、Pytest，以及前端和小程序 Node 测试。
- 容器与初期部署：Docker、Docker Compose，生产编排尚未实现。
- V1.0 不采用微服务、Kubernetes、Elasticsearch、服务注册中心或分布式事务中间件。
- 已否决路线：Taro、React、Next.js、NestJS、Prisma、PostgreSQL。

Java 是唯一核心业务后端。Python 只执行 AI 能力，不连接核心 MySQL，不修改订单、支付、库存、积分、虚拟币、佣金、财务和内容发布状态。

## 5. 工程与分层规则

1. 管理端、小程序、Java 后端、Python AI 服务分别构建和部署。
2. Java 按业务领域划分 Maven 模块，模块拥有自己的接口、应用、领域、持久化和基础设施实现。
3. Java 分层必须保持：
   - Controller 负责协议、校验、身份和响应映射。
   - Application Service 负责用例、授权、事务、幂等和公开端口。
   - Domain 负责状态、金额、库存、资格和账本不变量。
   - Mapper/Repository 负责本模块持久化。
   - Infrastructure/Adapter 隔离 Redis、支付、物流、对象存储、消息和 AI 供应商。
4. 禁止巨型 Controller、巨型 Service、万能 Utils、跨模块直接访问内部 Mapper/Entity 或直接写其他模块业务表。
5. DTO、VO、Entity 必须分离。
6. 前端页面只组合领域组件和服务，不复制业务终态，不在页面中实现金额、库存、权限或支付规则。
7. 只为当前真实职责创建目录和文件，不创建无用途的空壳模块。
8. 第三方支付、AI、物流、短信和对象存储必须通过适配器隔离，业务模块不得依赖供应商 SDK 类型。
9. 新依赖和版本变更必须经过兼容性验证；出现冲突先报告，不擅自更换主体技术。
10. 代码与模块遵守高内聚、低耦合和单一职责；只创建当前真实职责需要的文件和目录，不建立空壳模块或通用万能类。
11. 命名和目录保持领域语义与语言惯例：Java 包根为 `com.yunshangdongshi.<module>`，类名使用 PascalCase，方法/变量使用 camelCase，数据库使用 snake_case，Flyway 使用 `V<递增版本>__<snake_case说明>.sql`，Vue 页面和组件使用 PascalCase，TypeScript 服务/模型文件使用 kebab-case。
12. 前后端目录职责保持现状：管理端公共布局在 `src/components/layout`，领域模块在 `src/modules/<domain>`；Java 业务模块位于 `cloud-dongshi-modules/<domain>`；不得把业务规则复制到页面、公共工具类或其他模块。

## 6. 数据库与一致性规则

- 引擎使用 InnoDB，字符集使用 `utf8mb4`。
- 金额使用 `DECIMAL`，时间使用 `DATETIME(3)` 并按 UTC 存储。
- 结构变更只能通过新 Flyway 迁移完成，已发布迁移不得改写。
- 支付、退款、库存、教师虚拟币、积分和佣金使用可追溯记录或追加式账本，不得覆盖历史流水。
- 订单创建时固化商品、价格、村庄、地址、运费和佣金等必要快照。
- 订单与库存预留、余额与账本、支付事实与任务/事件记录必须在明确事务边界内完成。
- 外部渠道调用不得持有长数据库事务；结果未知进入中间态、补偿或人工队列，不得直接当作失败。
- 跨模块同步协作调用公开应用服务，异步协作使用任务表或后续发件箱，不得跨模块写表。
- 异步任务最终状态以 MySQL 为准；Worker 使用条件更新和租约，多实例不得重复持有同一任务。

## 7. API、权限与安全规则

- 公共 API 使用 `/api/v1`，契约登记在 `docs/api/openapi.yaml`。
- 统一使用业务码、消息、数据、`requestId` 和稳定 HTTP 状态。
- 写命令必须支持适用的 `Idempotency-Key`；关键业务另有数据库唯一业务编号。
- 权限采用 RBAC + Data Scope，必须区分 `organization_id` 和 `village_id`。
- 所有数据范围校验必须在 Java 后端执行，前端隐藏菜单不能代替授权。
- 跨村监督与村级负责人写操作分离。平台监督默认只读，不能绕过当前有效负责人执行村级写操作。
- 支付回调必须独立验签、校验金额和商户作用域、幂等处理，并保留查询、对账和异常处理入口。
- 密钥、令牌、支付私钥、完整手机号和完整地址不得进入日志、普通配置表或前端包。
- 普通业务账号不得修改或删除审计历史。
- AI 不可用时，商品、订单、售后和文旅人工路径必须继续可用。

## 8. 未确认规则与 GAP

- 不得关闭或删除尚未确认的 GAP。
- 不得把技术建议、可配置能力或代码已经存在等同于业务规则已经批准。
- `GAP-005` 未关闭前，不得硬编码一人多村、一村多人、平台管理员或负责人审批制度。
- `GAP-006` 未关闭前，不得启用真实微信支付或宣称已接入真实渠道对账。
- `GAP-007` 未关闭前，不得启用自动舍入、自动结算、划扣、冲正或正式会计结论。
- `GAP-014/015` 未关闭前，真实 AI、快递鸟、短信和对象存储生产配置保持禁用或测试状态。
- 其他 GAP 的处理始终遵循 `REQUIREMENT_GAPS.md` 和 `docs/development/需求缺口与待确认事项.md`。

## 9. 测试与质量门

- 单元测试覆盖领域规则、金额、状态机、权限和幂等。
- 集成测试覆盖 Controller、安全链、MyBatis-Plus、XML、Flyway、事务、唯一约束和并发。
- 跨组织、跨村、跨用户、文件、导出、回调和内部接口必须有拒绝测试。
- 管理端至少执行类型检查、生产构建和请求策略测试。
- 小程序至少执行 TypeScript 检查、请求策略和幂等测试。
- Python 服务执行 Pytest，覆盖健康检查、Schema、租约、供应商错误和降级。
- 前端页面和关键流程需要浏览器或微信开发者工具验收；外部供应商必须另做沙箱或契约测试。
- 不得用 Mock 通过替代真实 MySQL 并发、Flyway、备份恢复、支付准入或生产安全验收。

## 10. 文档同步规则

- 需求变化同步更新需求基线说明和缺口台账。
- 技术变化同步更新 `技术栈.md` 和 `TECHNICAL_DECISIONS.md`。
- 数据库变化同步更新数据库文档和 Flyway 迁移。
- API 变化同步更新 OpenAPI 和适用前端调用。
- 计划变化同步更新阶段规划、`DEVELOPMENT_PLAN.md` 和任务台账。
- 任务完成必须同步更新 `DEVELOPMENT_PROGRESS.md`，并附代码、测试或迁移证据。
- 重要阶段结束或交接前必须更新 `HANDOFF.md` 和 `DOCUMENT_INDEX.md`。
- 交接状态统一使用 `TODO`、`IN_PROGRESS`、`BLOCKED`、`DONE`、`CANCELLED`；历史任务表中的 `PARTIAL` 仅保留用于历史兼容。

## 11. Git 与工作区规则

- 开始前检查当前分支、远端、最近提交、暂存区和工作区。
- 不覆盖、回退、暂存、提交或清理用户未提交修改。
- 当前已知用户修改为根目录 `project.config.json`，包含本机小程序 AppID；除非用户明确授权，否则必须保持未提交状态。
- 不得强推，不得未经确认合并、重置或删除分支。
- 远端操作前先核对远程名称和最新分支状态。
- 提交必须只包含本任务相关文件，不把密钥、真实生产凭证、构建产物或用户本机配置带入。

## 12. 当前禁止事项

- 未获明确授权，不开始或继续业务代码开发。
- 不擅自修改已确认业务规则。
- 不把规划建议写成确定需求。
- 不把 P4 阶段完成写成 V1.0 全部完成或生产可上线。
- 不把 P5 当前交付范围完成写成 `TASK-P5-004`、`TASK-P5-006` 已实现或项目已具备生产上线条件；`GAP-016/013/017` 等未关闭 GAP 继续保留。
- 未经用户明确授权不开始 P6；P6 开始前必须重新核对 `GAP-014`、AI 服务边界、任务计划和实际工作区。
