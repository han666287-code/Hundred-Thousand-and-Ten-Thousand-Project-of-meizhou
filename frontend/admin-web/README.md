# 云上东石管理后台

Vue 3 + TypeScript + Vite + Element Plus + Vue Router + Pinia + Axios。

当前已实现平台、村级和广汽三类授权工作台，包含组织与村庄、商品、库存、订单、物流、售后、支付/运费/配置边界、教师虚拟币、财务、对账、村级运营、政务、消息公告、广汽车型/线索/活动/导出、文旅内容、分享和统计页面，以及积分/文旅采集未开放边界页。

## 本地运行

```powershell
npm ci
npm run dev -- --host 127.0.0.1 --port 5173
```

常用验证：

```powershell
npm test
npm run build
```

管理端默认连接 `/api/v1`，本地 Vite 代理目标为 `http://127.0.0.1:8080`。前端菜单和按钮隐藏不能代替 Java 后端的 RBAC + Data Scope 校验。
