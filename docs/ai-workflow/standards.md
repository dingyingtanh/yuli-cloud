# 郁离云盘编码规范

适用范围为用户网页端、独立管理端及 Java 服务端。版本以仓库的 [Maven 配置](../../yuli-cloud-server/pom.xml)和 [npm 锁文件](../../yuli-cloud-web/package-lock.json)为准。工作流约定来自[星空舰队 v1.1 第 7 节](policy.md)。

## Java 与数据库

- 目标版本为 Java 8，Spring Boot 2.6.1。采用阿里巴巴 P3C《Java 开发手册》黄山版中适用的命名、异常处理、集合、并发和数据库约定。构建时使用 POM 已配置的插件。P3C 为代码审查参考，当前 POM 未配置 P3C 自动扫描。[P3C 项目](https://github.com/alibaba/p3c)
- 保持现有 `com.ding` 包结构和映射关系。公共端点、事务、缓存一致性及资源归属等复杂约束用中文说明，公共 Java 接口优先使用 Javadoc。涉及存量记录时核对 Mapper 接口及 XML，说明空值、分页、事务与失败恢复行为。
- 使用现有响应与异常处理约定。服务端检查会话、资源归属与管理员权限；输出示例和诊断信息时移除账号凭据、会话值和私密文件信息。

## Vue 与 JavaScript

- 沿用 Vue 3、Vue Router 4、Element Plus 2 和 Vite 5。按页面、组件、请求工具的现有职责组织修改；复用统一的请求与消息处理。公共组件变更检查所有调用方及事件、属性、插槽的兼容性。[Vue 3 文档](https://cn.vuejs.org/guide/introduction.html)
- 使用有语义的英文标识符。保持修改文件的编码、缩进和换行；新增的重要业务注释用简体中文说明约束。用户可见品牌采用[品牌说明](../brand-guide.md)中的「郁离云盘 / YULI CLOUD」。现有接口、存储键及包名沿用实际契约，迁移另行评估。
- 按实际用户路径检查加载中、空数据、异常和权限状态。页面构建、组件交互和后端联调分别记录结果。
