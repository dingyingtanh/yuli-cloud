package com.ding.utils;

import com.ding.entity.constants.Constants;

import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.RandomStringUtils;


/**
 * @author 丁颖
 * @version 1.0
 */
/*
* 向邮箱发送验证码
* */
public class StringTools {
    /**生产随机数*/
    public static final String getRandomNumber(Integer count){
        return RandomStringUtils.random(count,false,true);
/**       count参数指定了要生成的随机字符串的长度。
        第一个false表示生成的字符串只包含字母（如果为true则可能包含字母和数字）。
        第二个false表示生成的字符串全部为小写字母（如果为true则可能包含大写和小写字母）*/
    }
    public static final String getRandomString(Integer count){
        return RandomStringUtils.random(count,true,true);
/**        count参数指定了要生成的随机字符串的长度。
        第一个false表示生成的字符串只包含字母（如果为true则可能包含字母和数字）。
        第二个false表示生成的字符串全部为小写字母（如果为true则可能包含大写和小写字母）*/
    }
    /**
    首先检查字符串是否为 null。
       接着判断是否等于空字符串 ""。
       然后判断是否等于字符串 "null"。
       还判断是否等于空字符 "\u0000"。
       最后，如果以上条件都不满足，再检查去除首尾空白后的字符串是否为空字符串，如果是则返回 true，否则返回 false。*/
    public static boolean isEmpty(String str){
        if (null == str || "".equals(str) || "null".equals(str) || "\u0000".equals(str)){
            return true;
        }else if ("".equals(str.trim())){
            return true;
        }
        return false;
    }
    public static String encodeByMd5(String originString){
        return isEmpty(originString)?null: DigestUtils.md5Hex(originString);
    }
    /*
    * 不能越级去读取文件*/
    public static boolean pathIsOk(String path){
        if (StringTools.isEmpty(path)){
            return true;
        }
        if (path.contains("../")||path.contains("..\\")){
            return false;
        }
        return true;
    }
    /*重新拼写文件名字*/
    public static String rename(String fileName){
        String filePath = getFileNameNoSuffix(fileName);
        String suffix = getFileSuffix(fileName);
        return filePath+"_"+getRandomString(Constants.LENGTH_5)+suffix;
    }
    /*拿文件名称*/
    public static String getFileNameNoSuffix(String fileName){
        Integer index = fileName.lastIndexOf(".");
        if (index == -1){
            return fileName;
        }
        fileName =fileName.substring(0,index);
        return fileName;
    }
    /*拿文件后缀*/
    public static String getFileSuffix(String fileName){
        Integer index = fileName.lastIndexOf(".");
        if (index == -1){
            return "";
        }
        String suffix =fileName.substring(index);
        return suffix;
    }
}
