package com.ding.entity.dto;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
/*
* qq登录返回参数
* */
public class QQInfoDto {
    private Integer ret;
    private String msg;
    private String nickname;
    private String figureurl_gg_1;
    private String figureurl_gg_2;
    private String gender;

    public Integer getRet() {
        return ret;
    }

    public void setRet(Integer ret) {
        this.ret = ret;
    }

    public String getMsg() {
        return msg;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getFigureurl_gg_1() {
        return figureurl_gg_1;
    }

    public void setFigureurl_gg_1(String figureurl_gg_1) {
        this.figureurl_gg_1 = figureurl_gg_1;
    }

    public String getFigureurl_gg_2() {
        return figureurl_gg_2;
    }

    public void setFigureurl_gg_2(String figureurl_gg_2) {
        this.figureurl_gg_2 = figureurl_gg_2;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }
}
