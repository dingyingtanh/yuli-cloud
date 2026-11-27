package com.ding.enums;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
public enum FileFolderTypeEnums {
    FILE(0,"文件"),
    FOLDER(1,"目录");
    private Integer type;
    private String desc;

     FileFolderTypeEnums(Integer type, String desc) {
        this.type = type;
        this.desc = desc;
    }
    public Integer getType() {
        return type;
    }

    public String getDesc() {
        return desc;
    }
}
