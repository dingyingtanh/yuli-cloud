# 郁离云盘管理端

系统设置、用户管理和用户文件管理使用独立的 Vue 应用。入口是 `/admin/`。管理端从 `/api/getUserInfo` 读取当前服务端会话，管理员可直接进入；首次访问可使用现有云盘账号和图片验证码登录。退出管理端会结束同一站点的云盘会话。

## 开发与构建

先按[服务端教程](../yuli-cloud-server/README.md)准备一个已注册的开发账号，将它的邮箱加入服务端的 `YULI_ADMIN_EMAILS`。多个邮箱用英文逗号分隔，逗号后不加空格。重启服务端并重新登录，使邮箱配置在新会话中生效。

准备 Node.js 22 和 npm，在本目录运行以下命令安装锁定依赖并启动管理端。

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

## 练习：查询一个用户的空间用量

1. 用刚配置的管理员账号登录。后台默认打开「用户文件」，可按文件名搜索，点击目录继续浏览，或点击文件名预览。
2. 进入「用户管理」，输入开发账号的昵称并点击「查询」。在对应行查看账号状态、已用空间和总空间。需要给测试账号扩容时，「调整空间」接受以 MB 为单位的增减量，例如输入 `100` 表示在现有配额上增加 100 MB。

   ![按昵称查询演示账号「晨星」，结果显示已用 48 MB、总配额 1 GB，账号状态为启用](../docs/images/admin-user-space.png)

3. 打开「系统设置」查看「初始化空间大小」。这里的容量用于新注册用户，刚才查询的已有账号可在「用户管理」单独调整。此页也可维护注册验证邮件的标题和内容，编辑邮件正文时保留 `%s`，服务端发信时会在此处填入验证码。

普通账号会看到「访问受限」，可使用「切换账号」重新登录。如果显示「连接失败」，先检查服务端 8081 端口，再点击「重新验证」。

## 页面与接口

| 浏览器路径 | 对应代码 | 用途 |
| --- | --- | --- |
| `/admin/settings/fileList` | [FileList.vue](src/views/admin/FileList.vue) | 查看用户文件、目录和预览 |
| `/admin/settings/userList` | [UserList.vue](src/views/admin/UserList.vue) | 筛选用户、调整配额、启用或禁用账号 |
| `/admin/settings/sysSetting` | [SysSetting.vue](src/views/admin/SysSetting.vue) | 读写注册邮件模板和初始空间 |

进入页面时，[路由守卫](src/router/index.js)调用[会话检查](src/utils/session.js)，通过 `/api/getUserInfo` 确认管理员身份。业务页面通过[请求工具](src/utils/Request.js)访问 `/api/admin/` 下的接口，由服务端的 [AdminController](../yuli-cloud-server/src/main/java/com/ding/controller/AdminController.java) 接收。

## 静态托管

| 请求路径 | 处理方式 |
| --- | --- |
| `/api/*` | 将原始路径转发到现有 Spring 服务，包括会话 Cookie 和文件流。 |
| `/admin/`、`/admin/*` | 从管理端 `dist/` 提供静态资源，前端页面深链接回落到管理端的 `index.html`。 |
| `/` 及其他用户页面 | 从用户端 `dist/` 提供静态资源，前端页面深链接回落到用户端的 `index.html`。 |

三个原有书签 `/settings/fileList`、`/settings/userList` 和 `/settings/sysSetting` 由用户端转入对应的 `/admin/settings/…` 页面，保留查询参数和片段。
