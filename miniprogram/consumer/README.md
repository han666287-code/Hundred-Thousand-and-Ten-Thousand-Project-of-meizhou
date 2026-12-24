# 云上东石消费者小程序

微信原生小程序 + TypeScript + WXML + WXSS。

## 本地预览

1. 确认本机后端已启动并监听 `http://127.0.0.1:8080`，MySQL 预览库可用。
2. 打开微信开发者工具，推荐导入目录 `D:\云上东石\miniprogram\consumer`；也可以导入仓库根目录 `D:\云上东石`，根目录 `project.config.json` 已指向 `miniprogram/consumer/miniprogram/`。
3. AppID 使用游客/测试 AppID（`touristappid`），并保持“不校验合法域名”开启（`project.config.json` 已设置 `urlCheck: false`）。
4. 开发环境（`develop`）下小程序 API 自动指向 `http://127.0.0.1:8080/api/v1`。
5. 编译后进入启动页，在“开发预览登录”输入本地后端管理员账号与密码，登录后可进入商城、购物车、订单、物流和售后页。
6. 订单页可点击“查看物流”或“申请售后”跳转；售后页可查询订单明细、提交售后申请并查看我的售后记录。

## 环境说明

- 体验版和正式版需要配置已备案的 HTTPS 合法域名，并将 `request.ts` 中的非开发地址替换为实际 API 域名。
- 真实微信登录依赖微信 AppID/AppSecret 与后端微信身份网关；未配置前仅支持开发环境预览登录。

