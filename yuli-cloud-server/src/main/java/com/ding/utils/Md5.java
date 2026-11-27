package com.ding.utils;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
public class Md5 {
    public static void main(String[] args) {
        String s = StringTools.encodeByMd5("dy123456");
        System.out.println(s);
    }
}
