# Java 核心业务后端

Java 25 + Spring Boot 4.2.1 + MyBatis-Plus 3.5.19 + Maven。

当前 Maven Reactor 包含 23 个项目，其中 17 个业务/支撑子模块已落地，覆盖身份、组织、村庄、系统、审计、任务、商品、库存、订单、支付、售后、物流、评价、教师虚拟币、财务、广汽和文旅。`points` 与 `ai` 为规划模块，尚未创建。

Flyway 当前迁移至 V39，OpenAPI 契约版本为 `0.38.0`。最近完整验证为 24 个测试套件、122 项测试（API 模块 112 项），详细证据见 `docs/测试p0-p5已完成部分测试报告.md`。

```powershell
.\mvnw.cmd verify
```

运行完整 MySQL/S3Mock 条件测试时，需要通过环境变量注入 `MYSQL_TEST_URL`、`MYSQL_TEST_USERNAME`、`MYSQL_TEST_PASSWORD`、`MINIO_TEST_ENDPOINT`、`MINIO_TEST_ACCESS_KEY` 和 `MINIO_TEST_SECRET_KEY`；不得把真实凭据提交仓库。
