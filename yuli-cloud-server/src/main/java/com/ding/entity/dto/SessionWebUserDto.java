package com.ding.entity.dto;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
/*
* 登录返回数局
* */
public class SessionWebUserDto {
    private String  nickName;
    private String  userId;
    private Boolean  isAdmin;
    private String avatar;

    public String getNickName() {
        return nickName;
    }

    public void setNickName(String nickName) {
        this.nickName = nickName;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Boolean getIsAdmin() {
        return isAdmin;
    }

    public void setIsAdmin(Boolean isAdmin) {
        this.isAdmin = isAdmin;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }
}
