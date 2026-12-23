# 云上东石

云上东石 V1.0 采用前后端分离、Java 模块化单体和独立 Python AI 服务。当前处于 P1 技术基线与工程初始化阶段，不包含业务模块。

## 工程

| 路径 | 技术与职责 |
|---|---|
| `frontend/admin-web` | Vue 3 + TypeScript + Vite 管理端 |
| `miniprogram/consumer` | 微信原生小程序 + TypeScript |
| `backend/java` | Java 25 + Spring Boot 4.2.1 + MyBatis-Plus 3.5.19 |
| `services/ai-service` | Python 3.13 + FastAPI + Pydantic 2 |
| `database/migrations` | Flyway 迁移 |
| `docs/development` | 统一规划文档 |
| `docs/api` | OpenAPI 契约 |

## 基础验证

```powershell
cd frontend/admin-web
npm ci
npm run build

cd ../../miniprogram/consumer
npm ci
npm run typecheck

cd ../../backend/java
./mvnw test

cd ../../services/ai-service
python -m venv .venv
.venv/Scripts/python -m pip install -r requirements.lock
.venv/Scripts/python -m pytest -q
```

Java 工程要求 JDK 25 和 Maven Wrapper 对应的 Maven 3.9.16。真实 MySQL 迁移、Redis 和 Docker Compose 在后续阶段接入。

技术规则见 [技术栈.md](docs/development/技术栈.md)，阶段计划见 [开发阶段规划.md](docs/development/开发阶段规划.md)。
