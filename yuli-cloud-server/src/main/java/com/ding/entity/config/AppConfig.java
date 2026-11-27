package com.ding.entity.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
/*
* 引用application.properties里面的类容
* */
@Configuration("appConfig")
public class AppConfig {
    /*邮箱账号*/
    @Value("${spring.mail.username:}")
    private String sendUserName;
    /*确认是否是超级管理员*/
    @Value("${admin.emails}")
    private String adminEmails;
    /*头像存储地址*/
    @Value("${project.folder}")
    private String projectFolder;
    /*qq登录相关*/
    @Value("${qq.app.id}")
    private String qqAppId;
    @Value("${qq.app.key}")
    private String qqAppKey;
    @Value("${qq.url.authorization}")
    private String qqUrlAuthorization;
    @Value("${qq.url.access.token}")
    private String qqUrlAccessToken;
    @Value("${qq.url.openid}")
    private String qqUrlOpenid;
    @Value("${qq.url.user.info}")
    private String qqUrlUserInfo;
    @Value("${qq.url.redirect}")
    private String qqUrlRedirect;

    public String getQqAppId() {
        return qqAppId;
    }

    public String getQqAppKey() {
        return qqAppKey;
    }

    public String getQqUrlAccessToken() {
        return qqUrlAccessToken;
    }

    public String getQqUrlOpenid() {
        return qqUrlOpenid;
    }

    public String getQqUrlUserInfo() {
        return qqUrlUserInfo;
    }

    public String getQqUrlRedirect() {
        return qqUrlRedirect;
    }

    public String getQqUrlAuthorization() {
        return qqUrlAuthorization;
    }

    public String getProjectFolder() {
        return projectFolder;
    }

    public String getAdminEmails() {
        return adminEmails;
    }

    public String getSendUserName() {
        return sendUserName;
    }
}
