package com.ding.enums;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
public enum VerifyRegexEnum {
    NO("","不校验"),
    EMAIL("^[\\w-]+(\\.[\\w-]+)*@[\\w-]+(\\.[\\w-]+)+$", "邮箱"),
    PASSWORD("^(?=.*\\d)(?=.*[a-zA-2])[\\da-zA-2~!@#$号^&* ]{8,}$","只能是数字，字母，特殊字符 8-18位");

    private String regex;
    private String desc;
    private VerifyRegexEnum(String regex, String desc) {
        this.regex = regex;
        this.desc = desc;
    }
    public String getRegex() {
        return regex;
    }
    public String getDesc() {
        return desc;
    }
}
