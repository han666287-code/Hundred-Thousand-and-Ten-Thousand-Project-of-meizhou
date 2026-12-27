# 云上东石 R0 OpenAPI 与 Controller 差异报告

## 1. 审计范围

- 静态解析 67 个 `*Controller.java` 的类级和方法级映射。
- 比较 `docs/api/openapi.yaml` 的路径、HTTP Method、operationId 和 schema 引用。
- 检查内容：Controller 方法映射、OpenAPI 路径/操作、operationId 唯一性、schema 引用、未使用占位 schema。
- 状态说明：逐路径和方法对照为 `STATIC_CONFIRMED`；匹配操作的 DTO 字段、Bean Validation、响应 VO 和实际运行表现未全部逐字段验证，标记 `NEEDS_VERIFICATION`。

## 2. 数量结果

| 项目 | 实际值 | 结论 |
|---|---:|---|
| Controller 文件 | 67 | `STATIC_CONFIRMED` |
| Controller 声明操作 | 251 | `STATIC_CONFIRMED` |
| OpenAPI 路径 | 195 | `STATIC_CONFIRMED` |
| OpenAPI 操作 | 228 | `STATIC_CONFIRMED` |
| OpenAPI 缺少的 Controller 操作 | 23 | `STATIC_CONFIRMED` |
| OpenAPI 中无对应 Controller 的额外操作 | 0 | `STATIC_CONFIRMED` |
| OpenAPI operationId | 228 | `STATIC_CONFIRMED` |
| 重复 operationId | 0 | `STATIC_CONFIRMED` |
| OpenAPI schema | 360 | `STATIC_CONFIRMED` |
| schema 引用 | 655 | `STATIC_CONFIRMED` |
| 缺失 schema 引用 | 0 | `STATIC_CONFIRMED` |
| 未引用占位 schema | 1 | `STATIC_CONFIRMED` |

## 3. 接口分类

按 Controller 的实际完整路径静态分类：

| 分类 | 数量 | 说明 |
|---|---:|---|
| 管理接口 `/api/v1/admin/**` | 139 | 管理端业务接口 |
| 公开或用户接口 | 104 | 公开查询、用户本人业务和普通管理外业务 |
| 公开认证接口 | 4 | 管理员登录/刷新、微信登录/刷新 |
| 已认证认证接口 | 1 | 管理员退出 |
| 回调接口 | 2 | 支付回调、退款回调 |
| 健康接口 | 1 | 系统健康检查 |
| Java 内部接口 `/api/v1/internal/**` | 0 | 当前不存在 Java/Python 内部任务接口 |
| 合计 | 251 | 与 Controller 声明一致 |

## 4. OpenAPI 缺少的 23 个实际操作

| HTTP Method | 路径 | Controller | 权限/访问边界 |
|---|---|---|---|
| POST | `/api/v1/admin/account-relations` | `AccountRelationController` | `user:manage` |
| POST | `/api/v1/admin/teacher-imports/preview` | `TeacherImportController` | `teacher:import` + 组织范围 |
| POST | `/api/v1/admin/teacher-imports/{batchNo}/confirm` | `TeacherImportController` | `teacher:import` + 批次组织范围 |
| GET | `/api/v1/audit-events` | `AuditController` | `audit:read` + 组织/村庄范围 |
| POST | `/api/v1/auth/admin/login` | `AdminAuthController` | 公开 |
| POST | `/api/v1/auth/admin/refresh` | `AdminAuthController` | 公开 |
| POST | `/api/v1/auth/admin/logout` | `AdminAuthController` | 已认证并撤销会话 |
| POST | `/api/v1/auth/wechat/login` | `WechatAuthController` | 公开，真实网关当前未配置 |
| POST | `/api/v1/auth/wechat/refresh` | `WechatAuthController` | 公开刷新令牌 |
| POST | `/api/v1/files/upload-sessions` | `FileController` | 已认证，文件所有者和业务范围校验 |
| POST | `/api/v1/files/{uploadNo}/confirm` | `FileController` | 已认证，仅上传会话所有者 |
| GET | `/api/v1/files/{fileNo}/url` | `FileController` | 已认证，所有者/权限/Data Scope |
| GET | `/api/v1/users/me` | `IdentityProfileController` | 当前用户本人 |
| PATCH | `/api/v1/users/me` | `IdentityProfileController` | 当前用户本人 |
| GET | `/api/v1/users/me/addresses` | `IdentityProfileController` | 当前用户本人 |
| POST | `/api/v1/users/me/addresses` | `IdentityProfileController` | 当前用户本人 |
| DELETE | `/api/v1/users/me/addresses/{addressId}` | `IdentityProfileController` | 当前用户本人 |
| POST | `/api/v1/users/me/mobile/bind` | `IdentityProfileController` | 当前用户本人，手机号验证网关当前不可用 |
| POST | `/api/v1/users/me/teacher/activate` | `IdentityProfileController` | 当前用户本人，教师预建匹配 |
| POST | `/api/v1/users/me/closure` | `IdentityProfileController` | 当前用户本人 |
| GET | `/api/v1/users/me/permissions` | `PermissionController` | 当前用户本人 |
| POST | `/api/v1/villages/{villageId}/licenses` | `VillageController` | `village:manage` + 目标范围 |
| POST | `/api/v1/villages/{villageId}/licenses/review` | `VillageController` | `village:manage` + 目标范围 |

## 5. 差异分类与原因

1. 认证和用户本人接口共 12 项未登记，说明 OpenAPI 未覆盖 P2 的基础身份能力。
2. 文件和审计共 4 项未登记，说明系统支撑接口契约不完整。
3. 教师导入、账号关系、村庄营业执照共 5 项未登记，管理端权限契约不完整。
4. 文件、教师导入和部分认证接口涉及 Multipart、令牌或敏感资料，需明确脱敏响应和安全要求后再补契约，不能仅复制 DTO。
5. 23 项缺失属于 OpenAPI 契约差异，不等同于对应 Controller 未实现。

## 6. Schema 检查

- `InventoryInventoryListResponsePlaceholder` 定义存在，但无任何引用，属于明确可移除的占位 schema。
- 655 个 schema `$ref` 均有对应定义，未发现悬空引用。
- 228 个 operationId 均存在且不重复。
- OpenAPI 版本号为 `0.38.0`。

## 7. 未能完成的验证

- 匹配的 228 个操作尚未逐项证明 DTO 字段、必填校验、分页、金额类型、响应 VO、错误码与 OpenAPI 完全一致。
- 权限要求是依据 Controller/Application Service 源码静态记录，未在实际运行环境逐接口调用验证。
- 回调接口的验签行为需结合安全测试和服务实现审计，OpenAPI 文本不能单独证明安全。

## 8. 结论

- 差异结论：`STATIC_CONFIRMED`
- 实际运行契约一致性：`NEEDS_VERIFICATION`
- 主要整改任务：P5R-01，后续接口新增由各业务 P5R 任务同步 OpenAPI。
- 本报告不修改 OpenAPI，不生成代码，不执行接口调用测试。
