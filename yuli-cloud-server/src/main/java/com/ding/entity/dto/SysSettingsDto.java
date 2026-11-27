package com.ding.entity.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.io.Serializable;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class SysSettingsDto implements Serializable {
    /*
    * 注册发送邮箱标题
    * */
    private String registerEmailTitle = "郁离云盘邮箱验证码";
    /*
    * 注册发送邮箱的类容
    * */
    private String registerEmailContent = "您的郁离云盘邮箱验证码为 %s，有效期为 15 分钟。";
    /*
    * 用户初始化的大小 5M
    * */
    private Integer userInitUseSpace = 5;

    public String getRegisterEmailTitle() {
        return registerEmailTitle;
    }

    public void setRegisterEmailTitle(String registerEmailTitle) {
        this.registerEmailTitle = registerEmailTitle;
    }

    public String getRegisterEmailContent() {
        return registerEmailContent;
    }

    public void setRegisterEmailContent(String registerEmailContent) {
        this.registerEmailContent = registerEmailContent;
    }

    public Integer getUserInitUseSpace() {
        return userInitUseSpace;
    }

    public void setUserInitUseSpace(Integer userInitUseSpace) {
        this.userInitUseSpace = userInitUseSpace;
    }
}
