package com.ding.enums;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
/*
* dleFlag的枚举
* */
public enum FileDelFlagEnum {
    DEL(0,"删除"),
    RECYCLE(1,"回收站"),
    USING(2,"使用中");

    private Integer flag;
    private String desc;

    FileDelFlagEnum(Integer flag, String desc) {
        this.flag = flag;
        this.desc = desc;
    }

    public Integer getFlag() {
        return flag;
    }

    public String getDesc() {
        return desc;
    }
}
