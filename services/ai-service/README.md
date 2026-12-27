# 云上东石 AI 服务

Python 3.13 + FastAPI + Pydantic 2。

P1 只包含内部健康接口，不连接核心数据库，不实现模型供应商或业务任务。

当前本地骨架服务启动方式：

```powershell
.\.venv\Scripts\uvicorn.exe app.main:app --host 127.0.0.1 --port 8000
```

健康接口：`GET http://127.0.0.1:8000/internal/v1/health`。P6 尚未开始，真实 AI 供应商、模型、内部任务和业务能力均未实现，并继续受 `GAP-014` 管理。
