package com.ding.utils;

import com.ding.enums.VerifyRegexEnum;

import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
/*
* AOP拦截器
* */
public class VerifyUtils {
    /*首先，检查传入的正则表达式regex是否为空。
    如果为空（通过StringTools.isEmpty(regex)判断），则直接返回false，表示验证失败。
    如果正则表达式不为空，则使用java.util.regex.Pattern类的compile方法将正则表达式编译成一个Pattern对象。
    接着，通过pattern.matcher(value)创建一个Matcher对象，用于将正则表达式与输入的字符串value进行匹配操作。
    最后，返回matcher.matches()的结果，这个结果表示整个字符串value是否完全匹配给定的正则表达式。*/
    public static boolean verify(String regex,String value){
        if (StringTools.isEmpty(regex)){
            return false;
        }
        Pattern pattern = Pattern.compile(regex);
        Matcher matcher = pattern.matcher(value);
        return matcher.matches();
    }
    public static boolean verify(VerifyRegexEnum regex, String value){
        return verify(regex.getRegex(),value);
    }
}
