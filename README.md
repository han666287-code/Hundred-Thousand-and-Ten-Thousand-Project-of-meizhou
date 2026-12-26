# 云上东石 V1.0

云上东石采用“前后端分离 + Java 模块化单体 + 独立 Python AI 服务”。当前 P5 当前交付范围已完成，下一阶段为 P6：

- P1、P2、P3 已完成。
- P4 阶段已完成验收（`TASK-P4-001` 至 `TASK-P4-011`）。
- P5 当前交付范围已完成并通过阶段验收：车型/线索/活动导出、文旅内容、政务栏目页面、站内消息/公告/未读/订阅失败重试、商品分享/访问/订单归因、版本化只读统计投影及管理端/小程序页面已完成；`TASK-P5-004` 积分和 `TASK-P5-006` 外部采集按用户要求暂留空，相关 GAP 未关闭。
- P6、P7 尚未开始。
- 当前不具备生产上线条件。

跨对话开发请先读取 [AGENTS.md](AGENTS.md)、[HANDOFF.md](HANDOFF.md) 和 [DOCUMENT_INDEX.md](DOCUMENT_INDEX.md)。

## 工程结构

| 路径 | 技术与职责 |
|---|---|
| `frontend/admin-web` | Vue 3 + TypeScript + Vite + Element Plus + Vue Router + Pinia + Axios |
| `miniprogram/consumer` | 微信原生小程序 + TypeScript + WXML + WXSS |
| `backend/java` | Java 25 + Spring Boot 4.2.1 + MyBatis-Plus 3.5.19 + Spring Security，模块化单体 API 与 Worker |
| `services/ai-service` | Python 3.13 + FastAPI + Pydantic 2，当前仅健康骨架 |
| `database/migrations` | MySQL 8.4 + Flyway，当前迁移至 V39 |
| `docs/api` | OpenAPI 契约，当前版本 `0.38.0` |
| `docs/development` | 技术、架构、数据库、模块、阶段、任务、GAP 和验收文档 |

## 当前文档

- 当前进度与交接：[DEVELOPMENT_PROGRESS.md](DEVELOPMENT_PROGRESS.md)、[HANDOFF.md](HANDOFF.md)
- 开发计划：[DEVELOPMENT_PLAN.md](DEVELOPMENT_PLAN.md)
- 技术决策：[TECHNICAL_DECISIONS.md](TECHNICAL_DECISIONS.md)
- 需求缺口：[REQUIREMENT_GAPS.md](REQUIREMENT_GAPS.md)
- 正式技术栈：[技术栈.md](docs/development/技术栈.md)
- 正式总体架构：[系统总体架构.md](docs/development/系统总体架构.md)
- 正式数据库设计：[数据库设计文档.md](docs/development/数据库设计文档.md)
- 阶段与任务：[开发阶段规划.md](docs/development/开发阶段规划.md)、[开发任务清单.md](docs/development/开发任务清单.md)
- 当前回归：[P0-P5 测试报告](docs/测试p0-p5已完成部分测试报告.md)

## 基础验证

```powershell
cd frontend/admin-web
npm ci
npm test
npm run build

cd ../../miniprogram/consumer
npm ci
npm test
npm run typecheck

cd ../../backend/java
./mvnw verify

cd ../../services/ai-service
python -m venv .venv
.venv/Scripts/python -m pip install -r requirements.lock
.venv/Scripts/python -m pytest -q
```

Java 工程要求 JDK 25 和 Maven Wrapper 对应的 Maven 3.9.16。MySQL 8.4 迁移已接入并由 Flyway 管理；真实支付、真实物流、真实对象存储和真实 AI 供应商仍由 GAP 管理，生产 Docker Compose 尚未实现。

## 工作区注意

根目录 `project.config.json` 当前包含用户本机小程序配置，属于未提交修改。除非用户明确授权，不得暂存、提交、覆盖或回退。
