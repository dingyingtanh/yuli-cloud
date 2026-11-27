# 郁离云盘管理端

系统设置、用户管理和用户文件管理使用独立的 Vue 应用。入口是 `/admin/`。管理端从 `/api/getUserInfo` 读取当前服务端会话，管理员可直接进入；首次访问可使用现有云盘账号和图片验证码登录。退出管理端会结束同一站点的云盘会话。

## 开发与构建

在本目录运行以下命令安装锁定依赖并启动管理端。

```sh
npm ci
npm run dev
```

打开 [本地管理端](http://localhost:1025/admin/)。管理端和用户端的开发代理都将 `/api` 转发到 `localhost:8081`。管理员也可在[用户工作台](http://localhost:1024/)右上角的头像菜单中点击「后台管理 ↗」，在新标签页打开管理端。使用同一浏览器和主机名可复用登录会话。

```sh
npm run build
npm run preview
```

构建产物在本目录的 `dist/`。预览时在 Vite 打印的地址下打开 `/admin/`。

## 静态托管

| 请求路径 | 处理方式 |
| --- | --- |
| `/api/*` | 将原始路径转发到现有 Spring 服务，包括会话 Cookie 和文件流。 |
| `/admin/`、`/admin/*` | 从管理端 `dist/` 提供静态资源，前端页面深链接回落到管理端的 `index.html`。 |
| `/` 及其他用户页面 | 从用户端 `dist/` 提供静态资源，前端页面深链接回落到用户端的 `index.html`。 |

三个原有书签 `/settings/fileList`、`/settings/userList` 和 `/settings/sysSetting` 由用户端转入对应的 `/admin/settings/…` 页面，保留查询参数和片段。
