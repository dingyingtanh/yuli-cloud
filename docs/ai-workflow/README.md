# 郁离云盘 · 开发工作区

在 Codex 中打开整个 `yuli-cloud` 目录，即可对三个项目使用同一份[开发规则](../../AGENTS.md)。[星空舰队规范](policy.md)为 2026-11-25 的 v1.1 原文。[编码规范](standards.md)列出本项目适用的部分。品牌名称、标识和素材分别见[品牌说明](../brand-guide.md)与[原始 Logo](../../yuli-cloud-admin.png)。

## 模块与入口

| 目录 | 当前实现 | 从哪里开始 |
| --- | --- | --- |
| yuli-cloud-web | Vue 3.5.12、Vue Router 4.4.5、Element Plus 2.8.6、Vite 5.4.10。包含登录、文件、分享和回收站。 | [应用初始化](../../yuli-cloud-web/src/main.js)、[路由表](../../yuli-cloud-web/src/router/index.js)、[HTTP 请求](../../yuli-cloud-web/src/utils/Request.js) |
| yuli-cloud-server | Spring Boot 2.6.1、Java 8 的 Maven 单模块应用。请求经 Controller、Service、MyBatis Mapper 访问 MySQL，Redis 保存部分业务状态，本地磁盘保存文件。 | [启动类](../../yuli-cloud-server/src/main/java/com/ding/EasyPanApplication.java)、[服务接口](../../yuli-cloud-server/src/main/java/com/ding/controller)、[SQL 映射](../../yuli-cloud-server/src/main/resources/com/ding/mapper) |
| yuli-cloud-admin | 独立 Vue 管理端，提供系统设置、用户管理和用户文件页面，复用服务端登录会话。 | [管理端入口](../../yuli-cloud-admin/README.md)、[AdminController](../../yuli-cloud-server/src/main/java/com/ding/controller/AdminController.java) |

开发联调使用网页端 1024 端口，[Vite 配置](../../yuli-cloud-web/vite.config.js)将 `/api` 转发至 `localhost:8081`。管理端开发服务使用 1025 端口，网页端开发服务将 `/admin/` 转发到管理端。例如系统设置页面为 `/admin/settings/sysSetting`，后端管理接口位于 `/api/admin` 下。实际端口以本次启动输出为准。启动后端前准备开发用 MySQL、Redis、可写文件目录；涉及视频处理时需 FFmpeg，邮件及第三方登录需相应配置。当前工作区未收录建库 SQL。

网页端使用[横版 Logo](../../yuli-cloud-web/src/assets/brand/yuli-cloud-logo.png)、[应用图标](../../yuli-cloud-web/src/assets/brand/yuli-cloud-icon.png)和[星港背景](../../yuli-cloud-web/src/assets/brand/yuli-cloud-home.webp)。[文件格式图标](../../yuli-cloud-web/public/file-types.svg)用于用户文件和分享页面，独立管理端随自身产物发布所需图标。

首次检出后，将服务端的 [application.properties.example](../../yuli-cloud-server/application.properties.example) 复制到 `yuli-cloud-server/src/main/resources/application.properties`。设置数据库用户 `YULI_DB_USER`、密码 `YULI_DB_PASSWORD` 和可写的绝对数据目录 `YULI_DATA_DIR`。邮件、管理员邮箱和 QQ 登录按需填写对应环境变量。本地配置由 Git 忽略。

线上、线下统一使用 MySQL 数据库 `yuli_cloud`。用 `YULI_DB_HOST` 和 `YULI_DB_PORT` 指定对应环境的 MySQL 实例。若部署平台通过 `SPRING_DATASOURCE_URL` 提供完整 JDBC 地址，其中的库名也应为 `yuli_cloud`。各实例须预先准备项目所需的表。

## 验证入口

命令从表中指定的目录运行。构建、单测与业务联调分别取证。

| 执行目录 | 用途 | 命令及判定 |
| --- | --- | --- |
| yuli-cloud-web | 本地开发、生产构建 | 有 npm 和锁定依赖时运行 `npm run dev` 或 `npm run build`。首次安装按锁文件执行 `npm ci`。当前 [package.json](../../yuli-cloud-web/package.json) 仅声明 dev、build、preview。 |
| yuli-cloud-server | 构建、测试与启动 | 安装可用的 JDK 和 Maven 后执行 `mvn "-DskipTests=false" verify`，核对实际执行的测试数量。开发配置就绪后用 `mvn spring-boot:run` 启动。 |
| yuli-cloud-admin | 管理端开发、构建与权限回归 | 在本目录运行 `npm ci`、`npm run build`、`npm run dev`。用管理员、普通用户、过期会话检查独立入口和管理接口。 |

**2026-11-27 接入基线**

- 网页端已补齐响应式样式和 Vite 配置所需的 terser 开发依赖，生产构建通过。Edge 已在桌面和手机视口验证新版登录首页，并使用模拟接口检查表单切换、分享提取页及工作台。
- 服务端 POM 和四份 Mapper XML 解析通过，映射命名空间均对应 Java 接口。接入时使用 Java 8 编译了 81 个源文件，另行验证了文件类型编号、大小写后缀、TIFF 和未知格式。
- 管理端拆分后的鉴权回归见 [AdminAuthorizationTest](../../yuli-cloud-server/src/test/java/com/ding/controller/AdminAuthorizationTest.java)。独立构建与联调结果记录在[迁移方案](plans/admin-split.md)。

## 项目技能

| 何时使用 | 本地入口 |
| --- | --- |
| 设计跨端接口或调整模块边界 | [software-architecture](../../.agents/skills/software-architecture/SKILL.md) |
| 复现故障、定位页面到服务端的断点 | [debugging](../../.agents/skills/debugging/SKILL.md) |
| 审查变更、接口兼容性和漏测 | [code-review](../../.agents/skills/code-review/SKILL.md) |
| 对照验收条件运行检查并记录结果 | [testing](../../.agents/skills/testing/SKILL.md) |

已通过本机 Codex 的 `codex debug prompt-input` 检查四个启动目录。在根目录启动时，共用规则和四个技能进入上下文；分别从三个子目录启动时，Codex 读取该目录的 AGENTS.md，须沿其中链接读取共用规则，按上表加载所需技能。本项目按当前会话实际暴露的角色分工，跨项目写入按文件串行整合。

在新会话中可用这条只读请求自检：`列出当前规则来源、四个工作流技能、Java 编码约束、重大变更审批规则和三个模块的验证入口。不要修改文件。`
