# 郁离云盘 · YULI CLOUD

郁离云盘是一套网页版个人网盘。用户可以上传、预览、分享和还原文件，管理员可以查看用户文件、调整用户容量和维护注册邮件设置。两个前端独立构建，共用一个 Java 服务端。

## 选择项目教程

| 项目 | 跟着教程可以做什么 | 默认本地入口 |
| --- | --- | --- |
| [服务端 · yuli-cloud-server](yuli-cloud-server/README.md) | 准备 MySQL、Redis 和文件目录，启动 API，用图片验证码检查服务 | `http://localhost:8081/api/checkCode` |
| [用户网页端 · yuli-cloud-web](yuli-cloud-web/README.md) | 登录、上传一个文本文件，用提取码分享，再从回收站还原 | `http://localhost:1024/` |
| [管理端 · yuli-cloud-admin](yuli-cloud-admin/README.md) | 配置管理员账号，登录后台，按昵称查询用户及其空间用量 | `http://localhost:1025/admin/` |

![郁离云盘登录页，左侧可用邮箱、密码和图形验证码登录，也可进入注册](docs/images/web-login.jpg)

## 第一次在本地运行

1. 按[服务端教程](yuli-cloud-server/README.md)准备已有业务表的 `yuli_cloud` 数据库。仓库没有建表脚本，首次搭建需要从已有项目环境取得匹配的表结构。启动 Redis 和服务端，在浏览器打开验证码地址，看到图片后继续。
2. 打开第二个终端，进入 `yuli-cloud-web`，执行 `npm ci` 和 `npm run dev`。在用户网页端使用开发账号登录。如果需要注册新账号，先配置服务端 SMTP 发信。
3. 如需管理功能，在服务端配置管理员邮箱，再开一个终端进入 `yuli-cloud-admin`，执行 `npm ci` 和 `npm run dev`。用该邮箱重新登录后，可从用户头像菜单进入「后台管理」，也可直接打开管理端地址。

## 三个项目如何配合

打开「首页 → 全部」时，网页端向 `/api/file/loadDataList` 请求当前目录。开发时 Vite 把请求转发到 8081，服务端按登录会话查询 MySQL 中的文件记录并返回分页结果。文件内容保存在服务端配置的磁盘目录，Redis 用于空间用量缓存、上传临时状态等数据。

管理页面位于 `/admin/`，管理接口位于 `/api/admin/`。开发时网页端把 `/admin/` 转发给 1025 上的独立管理端。部署两个前端时的静态路径和刷新回退规则见[管理端静态托管说明](yuli-cloud-admin/README.md#静态托管)。

开发约定、技术栈和各模块的检查命令见[项目索引](docs/ai-workflow/README.md)。
