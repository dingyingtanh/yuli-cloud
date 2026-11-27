package com.ding.annotaion;

import com.ding.enums.VerifyRegexEnum;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * @author 丁颖
 * @version 1.0
 * @date:2024/09/13
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER, ElementType.FIELD})
public @interface VerifyParam {
    /*
    * 最小数
    * */
    int min() default -1;
    /*
    * 最大数
    * */
    int max() default -1;
    /*
    * 是否必传
    * */
    boolean required() default false;
    /*
    * 正则校验 默认不校验
    * */
    VerifyRegexEnum regex() default VerifyRegexEnum.NO;
}
