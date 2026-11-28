# 郁离云盘 · 服务端

这是用户网页端和管理端共用的 Spring Boot 2.6.1 服务。MySQL 保存账号、文件目录和分享记录，上传内容保存在本地磁盘。Redis 保存系统设置、空间用量缓存和上传过程中的临时状态。

## 准备本地环境

- 安装 JDK 8 和 Maven，执行 `mvn -v` 确认 Maven 使用的 Java 版本。
- 准备 MySQL 数据库 `yuli_cloud`，从已有项目环境取得并导入匹配的表结构。仓库没有初始化 SQL。四份 [MyBatis 映射](src/main/resources/com/ding/mapper)分别使用 `user_info`、`email_code`、`tr_file_info` 和 `tr_file_share`。只有空库时，登录和文件列表查询都会缺表。
- 启动 Redis，示例配置连接 `localhost:6379` 的库 0。准备一个可写的绝对路径，用于上传分片、合并后的文件和日志。若要处理视频和生成媒体封面，请确保启动 Java 的终端能运行 `ffmpeg -version`。

## 配置并启动

以下示例使用 PowerShell，从 `yuli-cloud-server` 目录运行。首次启动时复制[配置模板](application.properties.example)，已有本地配置时沿用原文件。

```powershell
if (-not (Test-Path 'src/main/resources/application.properties')) {
    Copy-Item 'application.properties.example' 'src/main/resources/application.properties'
}
$dbLogin = Get-Credential -Message '请输入本地 MySQL 用户名和密码'
$env:YULI_DB_USER = $dbLogin.UserName
$env:YULI_DB_PASSWORD = $dbLogin.GetNetworkCredential().Password
$env:YULI_DATA_DIR = Join-Path $HOME 'yuli-cloud-data'
New-Item -ItemType Directory -Force -Path $env:YULI_DATA_DIR | Out-Null
mvn spring-boot:run
```

模板默认连接 `localhost:3306/yuli_cloud`。如果依赖位于其他主机，或需要注册和管理员功能，请在执行启动命令前设置相应变量。

| 场景 | 配置 |
| --- | --- |
| MySQL 或 Redis 使用其他地址 | MySQL 设置 `YULI_DB_HOST`、`YULI_DB_PORT`；Redis 设置 `SPRING_REDIS_HOST`、`SPRING_REDIS_PORT`。 |
| 注册或重置密码要发送验证码 | 模板使用 QQ 邮箱 SMTP。设置 `YULI_MAIL_USER` 和 `YULI_MAIL_PASSWORD` 为发信邮箱及其 SMTP 授权凭据。 |
| 登录管理端 | `YULI_ADMIN_EMAILS` 填写已有账号的邮箱，多个邮箱用英文逗号分隔。重启服务并重新登录后生效。 |

## 验证启动，再跟踪一次文件查询

1. 在浏览器打开[图片验证码](http://localhost:8081/api/checkCode)。看到验证码图片说明 HTTP 服务和 `/api` 路径可用。
2. 按[用户网页端教程](../yuli-cloud-web/README.md)启动网页并登录。打开浏览器开发者工具的网络面板，进入「首页 → 全部」，找到 `/api/file/loadDataList`。正常响应包含当前用户的分页文件列表，新账号的列表可以为空。
3. 对照[文件控制器](src/main/java/com/ding/controller/FileInfoController.java)看 `loadDataList` 如何从会话取得用户 ID 并限制查询范围，再沿[文件服务](src/main/java/com/ding/service/impl/FileInfoServiceImpl.java)找到 [FileInfoMapper.xml](src/main/resources/com/ding/mapper/FileInfoMapper.xml) 中对 `tr_file_info` 的查询。列表能返回但文件无法上传时，另查数据目录写权限和剩余配额。

![文件列表查询时序图：网页端传入目录，服务端按当前用户和目录查总数、分页读取使用中的记录，最后将结果返回网页端](../docs/images/file-list-query.svg)

## 测试与打包

```sh
mvn "-DskipTests=false" verify
```

POM 默认跳过测试，上述命令启用测试并打包。可在 `target/surefire-reports/` 查看测试报告，在 `target/` 找到 `yuli-cloud-server-1.0.jar`。使用相同的环境变量可通过 `java -jar target/yuli-cloud-server-1.0.jar` 启动。构建版本和入口类见 [pom.xml](pom.xml)。
